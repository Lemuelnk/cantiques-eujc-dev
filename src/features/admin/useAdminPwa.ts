import {useCallback, useEffect, useRef, useState} from 'react';
import type {AdminReport} from '../../services/adminReportService';
import {
  registerAdminPushSubscription,
  unregisterAdminPushSubscription,
} from '../../services/adminReportService';

export type PushServerStatus = 'idle' | 'synced' | 'backend_missing' | 'no_vapid' | 'error';

const AUTO_POLL_STORAGE_KEY = 'cantiques-eujc-admin-auto-poll';
const PENDING_UNSUBSCRIBE_STORAGE_KEY = 'cantiques-eujc-admin-pending-unsubscribes';

interface PendingUnsubscribeQueue {
  afterReplacement: string[];
  immediate: string[];
}

function readPendingUnsubscribeQueue(): PendingUnsubscribeQueue {
  const empty: PendingUnsubscribeQueue = {afterReplacement: [], immediate: []};
  try {
    const raw = localStorage.getItem(PENDING_UNSUBSCRIBE_STORAGE_KEY);
    if (!raw) return empty;
    const parsed = JSON.parse(raw) as Partial<PendingUnsubscribeQueue>;
    const validEndpoints = (items: unknown) =>
      Array.isArray(items)
        ? [...new Set(items.filter((item): item is string =>
            typeof item === 'string' && item.startsWith('https://') && item.length <= 1000,
          ))]
        : [];
    return {
      afterReplacement: validEndpoints(parsed.afterReplacement),
      immediate: validEndpoints(parsed.immediate),
    };
  } catch {
    return empty;
  }
}

function urlBase64ToUint8Array(base64String: string): Uint8Array<ArrayBuffer> {
  const padding = '='.repeat((4 - (base64String.length % 4)) % 4);
  const base64 = (base64String + padding).replace(/-/g, '+').replace(/_/g, '/');
  const rawData = window.atob(base64);
  const buffer = new ArrayBuffer(rawData.length);
  const outputArray = new Uint8Array(buffer);
  for (let i = 0; i < rawData.length; i += 1) {
    outputArray[i] = rawData.charCodeAt(i);
  }
  return outputArray;
}

/**
 * A subscription must be bound to the configured application-server key.
 * Browsers that do not expose applicationServerKey are treated as unknown/
 * incompatible so we do not silently keep an unverifiable subscription.
 */
function subscriptionMatchesVapidKey(
  subscription: PushSubscription,
  vapidPublicKey: string,
): boolean {
  const subscribedKey = subscription.options.applicationServerKey;
  if (!subscribedKey) return false;

  const actual = new Uint8Array(subscribedKey);
  const expected = urlBase64ToUint8Array(vapidPublicKey);
  if (actual.length !== expected.length) return false;

  return actual.every((byte, index) => byte === expected[index]);
}

async function waitForActiveRegistration(
  reg: ServiceWorkerRegistration,
): Promise<ServiceWorkerRegistration> {
  if (reg.active) return reg;
  const target = reg.installing || reg.waiting;
  if (!target) return reg;
  await new Promise<void>((resolve) => {
    const onStateChange = () => {
      if (target.state === 'activated' || target.state === 'redundant') {
        target.removeEventListener('statechange', onStateChange);
        resolve();
      }
    };
    target.addEventListener('statechange', onStateChange);
    window.setTimeout(resolve, 4000);
  });
  return reg;
}

export function isStandaloneAdminPwa(): boolean {
  if (typeof window === 'undefined') return false;
  const standaloneMatch = window.matchMedia?.('(display-mode: standalone)')?.matches;
  const iosStandalone = (navigator as unknown as {standalone?: boolean}).standalone === true;
  return Boolean(standaloneMatch || iosStandalone);
}

export function useAdminPwa(adminToken?: string) {
  const vapidPublicKey = String(import.meta.env.VITE_VAPID_PUBLIC_KEY || '').trim();
  const notificationsSupported =
    typeof window !== 'undefined' && 'Notification' in window && 'serviceWorker' in navigator;

  const [swRegistration, setSwRegistration] = useState<ServiceWorkerRegistration | null>(null);
  const [swReady, setSwReady] = useState(false);
  const [permission, setPermission] = useState<NotificationPermission | 'unsupported'>(() =>
    typeof window !== 'undefined' && 'Notification' in window
      ? Notification.permission
      : 'unsupported',
  );
  const [subscription, setSubscription] = useState<PushSubscription | null>(null);
  const [pendingUnsubscribeQueue, setPendingUnsubscribeQueue] = useState<PendingUnsubscribeQueue>(
    readPendingUnsubscribeQueue,
  );
  const pendingUnsubscribeQueueRef = useRef(pendingUnsubscribeQueue);

  const updatePendingUnsubscribeQueue = useCallback(
    (update: (current: PendingUnsubscribeQueue) => PendingUnsubscribeQueue) => {
      const next = update(pendingUnsubscribeQueueRef.current);
      pendingUnsubscribeQueueRef.current = next;
      try {
        localStorage.setItem(PENDING_UNSUBSCRIBE_STORAGE_KEY, JSON.stringify(next));
      } catch {
        // Keep the in-memory queue if browser storage is unavailable.
      }
      setPendingUnsubscribeQueue(next);
    },
    [],
  );

  const queuePendingUnsubscribe = useCallback(
    (endpoint: string, mode: 'afterReplacement' | 'immediate') => {
      if (!endpoint) return;
      updatePendingUnsubscribeQueue((current) => {
        const next: PendingUnsubscribeQueue = {
          afterReplacement: current.afterReplacement.filter((item) => item !== endpoint),
          immediate: current.immediate.filter((item) => item !== endpoint),
        };
        next[mode] = [...next[mode], endpoint];
        return next;
      });
    },
    [updatePendingUnsubscribeQueue],
  );

  const removePendingUnsubscribe = useCallback(
    (endpoint: string) => {
      updatePendingUnsubscribeQueue((current) => ({
        afterReplacement: current.afterReplacement.filter((item) => item !== endpoint),
        immediate: current.immediate.filter((item) => item !== endpoint),
      }));
    },
    [updatePendingUnsubscribeQueue],
  );
  const [pushStatus, setPushStatus] = useState<PushServerStatus>(() =>
    vapidPublicKey ? 'idle' : 'no_vapid',
  );
  const [busy, setBusy] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [autoPollEnabled, setAutoPollEnabledState] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem(AUTO_POLL_STORAGE_KEY);
      return saved === null ? true : saved === 'true';
    } catch {
      return true;
    }
  });

  const setAutoPollEnabled = useCallback((next: boolean) => {
    setAutoPollEnabledState(next);
    try {
      localStorage.setItem(AUTO_POLL_STORAGE_KEY, String(next));
    } catch {
      // Ignore storage failures
    }
  }, []);

  // Retry persisted cleanup work. A rotated endpoint is removed from the
  // server only after the replacement subscription has been accepted there.
  useEffect(() => {
    if (!adminToken) return;
    let cancelled = false;

    let retryTimer: number | undefined;

    const retryPendingUnsubscribes = async () => {
      try {
        for (const endpoint of [...pendingUnsubscribeQueueRef.current.immediate]) {
          if (cancelled) return;
          await unregisterAdminPushSubscription(adminToken, endpoint);
          if (!cancelled) removePendingUnsubscribe(endpoint);
        }

        const queue = pendingUnsubscribeQueueRef.current;
        if (queue.afterReplacement.length > 0) {
          // Never treat the stale subscription as its own replacement. This also
          // prevents an enable-flow race from deleting the endpoint prematurely.
          if (
            !subscription ||
            !vapidPublicKey ||
            !subscriptionMatchesVapidKey(subscription, vapidPublicKey) ||
            queue.afterReplacement.includes(subscription.endpoint)
          ) return;

          const replacement = await registerAdminPushSubscription(adminToken, subscription.toJSON());
          if (!replacement.supported) return;

          for (const endpoint of [...pendingUnsubscribeQueueRef.current.afterReplacement]) {
            if (cancelled) return;
            await unregisterAdminPushSubscription(adminToken, endpoint);
            if (!cancelled) removePendingUnsubscribe(endpoint);
          }
        }
      } catch {
        if (!cancelled) {
          setPushStatus('error');
          // Retry transient network/server failures without requiring a reload.
          retryTimer = window.setTimeout(() => void retryPendingUnsubscribes(), 30_000);
        }
      }
    };

    void retryPendingUnsubscribes();

    return () => {
      cancelled = true;
      if (retryTimer !== undefined) window.clearTimeout(retryTimer);
    };
  }, [adminToken, pendingUnsubscribeQueue, subscription, vapidPublicKey, removePendingUnsubscribe]);

  useEffect(() => {
    if (typeof window === 'undefined' || !('serviceWorker' in navigator)) return;
    let active = true;

    const registerAdminSw = async () => {
      try {
        const reg = await navigator.serviceWorker.register('/admin-sw.js', {
          scope: '/admin/',
        });
        const readyReg = await waitForActiveRegistration(reg);
        if (!active) return;
        setSwRegistration(readyReg);
        setSwReady(true);

        if ('pushManager' in readyReg) {
          let existing = await readyReg.pushManager.getSubscription();

          if (existing && vapidPublicKey && !subscriptionMatchesVapidKey(existing, vapidPublicKey)) {
            // Do not mutate a subscription while browser permission is blocked or undecided.
            // The user can complete the rotation from the explicit enable action later.
            if (Notification.permission !== 'granted') {
              if (active) {
                setErrorMessage('Un ancien abonnement Web Push a été détecté. Rétablissez d’abord l’autorisation des notifications dans les paramètres du navigateur.');
              }
              existing = null;
            } else {
              const staleEndpoint = existing.endpoint;
              const unsubscribed = await existing.unsubscribe();
              if (!unsubscribed) {
                throw new Error('Impossible de remplacer l’ancien abonnement Web Push.');
              }

              // Persist cleanup intent before attempting replacement. The backend
              // endpoint is retained until the replacement is registered successfully.
              if (active) queuePendingUnsubscribe(staleEndpoint, 'afterReplacement');
              existing = await readyReg.pushManager.subscribe({
                userVisibleOnly: true,
                applicationServerKey: urlBase64ToUint8Array(vapidPublicKey),
              });
            }
          }

          if (active) {
            setSubscription(existing);
            if (existing) {
              setPushStatus((prev) => (prev === 'idle' ? 'synced' : prev));
            }
          }
        }
      } catch (err) {
        if (active) {
          setPushStatus('error');
          setErrorMessage(
            err instanceof Error ? err.message : 'Initialisation des notifications impossible.',
          );
          console.warn('[Admin PWA] Service Worker registration skipped:', err);
        }
      }
    };

    void registerAdminSw();
    return () => {
      active = false;
    };
  }, [vapidPublicKey]);

  // Re-sync the current browser subscription when admin logs in with token.
  useEffect(() => {
    if (!adminToken || !subscription || !vapidPublicKey || !subscriptionMatchesVapidKey(subscription, vapidPublicKey)) return;
    let cancelled = false;
    registerAdminPushSubscription(adminToken, subscription.toJSON())
      .then((res) => {
        if (cancelled) return;
        setPushStatus(res.supported ? 'synced' : 'backend_missing');
      })
      .catch(() => {
        if (!cancelled) setPushStatus('error');
      });
    return () => {
      cancelled = true;
    };
  }, [adminToken, subscription, vapidPublicKey]);

  const showNotification = useCallback(
    async (
      title: string,
      options: {body: string; reportId?: string | null; tag?: string},
    ): Promise<boolean> => {
      if (!notificationsSupported || Notification.permission !== 'granted') return false;
      const targetUrl = options.reportId
        ? `/admin/?report=${encodeURIComponent(options.reportId)}`
        : '/admin/';
      const notifOptions: NotificationOptions = {
        body: options.body,
        icon: '/admin-pwa-192x192.png',
        badge: '/admin-pwa-192x192.png',
        tag: options.tag || (options.reportId ? `eujc-report-${options.reportId}` : 'eujc-admin'),
        data: {url: targetUrl, reportId: options.reportId || null},
      };

      if (swRegistration?.showNotification) {
        await swRegistration.showNotification(title, notifOptions);
        return true;
      }

      new Notification(title, notifOptions);
      return true;
    },
    [notificationsSupported, swRegistration],
  );

  const enableNotifications = useCallback(async (): Promise<{
    granted: boolean;
    subscribed: boolean;
    serverStatus: PushServerStatus;
  }> => {
    if (!notificationsSupported) {
      return {granted: false, subscribed: false, serverStatus: 'error'};
    }
    setBusy(true);
    setErrorMessage(null);
    try {
      const nextPermission = await Notification.requestPermission();
      setPermission(nextPermission);
      if (nextPermission !== 'granted') {
        return {granted: false, subscribed: false, serverStatus: pushStatus};
      }

      let reg = swRegistration;
      if (!reg) {
        reg = await waitForActiveRegistration(
          await navigator.serviceWorker.register('/admin-sw.js', {scope: '/admin/'}),
        );
        setSwRegistration(reg);
        setSwReady(true);
      }

      if (!vapidPublicKey) {
        setPushStatus('no_vapid');
        return {granted: true, subscribed: false, serverStatus: 'no_vapid'};
      }

      if (!('pushManager' in reg)) {
        setPushStatus('error');
        setErrorMessage('Web Push non supporté par ce navigateur.');
        return {granted: true, subscribed: false, serverStatus: 'error'};
      }

      let sub = await reg.pushManager.getSubscription();
      if (sub && !subscriptionMatchesVapidKey(sub, vapidPublicKey)) {
        const staleEndpoint = sub.endpoint;
        const unsubscribed = await sub.unsubscribe();
        if (!unsubscribed) {
          throw new Error('Impossible de remplacer l’ancien abonnement Web Push.');
        }
        queuePendingUnsubscribe(staleEndpoint, 'afterReplacement');
        sub = null;
      }

      if (!sub) {
        sub = await reg.pushManager.subscribe({
          userVisibleOnly: true,
          applicationServerKey: urlBase64ToUint8Array(vapidPublicKey),
        });
      }
      setSubscription(sub);

      if (adminToken) {
        const res = await registerAdminPushSubscription(adminToken, sub.toJSON());
        const status: PushServerStatus = res.supported ? 'synced' : 'backend_missing';
        setPushStatus(status);
        return {granted: true, subscribed: true, serverStatus: status};
      }

      setPushStatus('idle');
      return {granted: true, subscribed: true, serverStatus: 'idle'};
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Activation des notifications impossible.';
      setErrorMessage(msg);
      setPushStatus('error');
      return {granted: Notification.permission === 'granted', subscribed: false, serverStatus: 'error'};
    } finally {
      setBusy(false);
    }
  }, [adminToken, notificationsSupported, pushStatus, queuePendingUnsubscribe, swRegistration, vapidPublicKey]);

  const disablePushSubscription = useCallback(async () => {
    if (!subscription) return;
    setBusy(true);
    setErrorMessage(null);
    try {
      const endpoint = subscription.endpoint;
      const unsubscribed = await subscription.unsubscribe();
      if (!unsubscribed) {
        throw new Error('Le navigateur n’a pas confirmé la désinscription locale.');
      }
      setSubscription(null);
      if (adminToken) {
        try {
          await unregisterAdminPushSubscription(adminToken, endpoint);
        } catch (err) {
          // Explicit disable authorizes immediate server cleanup retries.
          queuePendingUnsubscribe(endpoint, 'immediate');
          throw err;
        }
      } else {
        queuePendingUnsubscribe(endpoint, 'immediate');
      }
      setPushStatus(vapidPublicKey ? 'idle' : 'no_vapid');
    } catch (err) {
      setErrorMessage(
        err instanceof Error ? err.message : 'Désinscription push impossible.',
      );
    } finally {
      setBusy(false);
    }
  }, [adminToken, queuePendingUnsubscribe, subscription, vapidPublicKey]);

  const sendTestNotification = useCallback(async () => {
    if (!notificationsSupported) return false;
    if (Notification.permission !== 'granted') {
      const res = await enableNotifications();
      if (!res.granted) return false;
    }
    return showNotification('Cantiques EUJC Admin', {
      body: 'Notifications push prêtes : vous serez alerté à chaque signalement.',
      tag: 'eujc-admin-test',
    });
  }, [enableNotifications, notificationsSupported, showNotification]);

  const notifyNewReports = useCallback(
    async (newReports: AdminReport[]) => {
      if (newReports.length === 0 || permission !== 'granted') return;
      if (newReports.length === 1) {
        const r = newReports[0];
        const title = r.cantiqueTitle || r.proposedTitle || r.categoryLabel || 'Nouveau signalement';
        const preview = r.proposedText || r.message || r.type;
        await showNotification(`Signalement : ${title}`, {
          body: `[${r.type}] ${preview}`.slice(0, 180),
          reportId: r.id,
        });
      } else {
        await showNotification(`${newReports.length} nouveaux signalements`, {
          body: newReports
            .slice(0, 3)
            .map((r) => r.cantiqueTitle || r.type)
            .join(' · '),
          reportId: newReports[0].id,
          tag: 'eujc-admin-batch',
        });
      }
    },
    [permission, showNotification],
  );

  return {
    notificationsSupported,
    swReady,
    permission,
    hasPushSubscription: Boolean(subscription),
    subscriptionJson: subscription ? JSON.stringify(subscription.toJSON(), null, 2) : null,
    hasVapidKey: Boolean(vapidPublicKey),
    pushStatus,
    busy,
    errorMessage,
    autoPollEnabled,
    setAutoPollEnabled,
    enableNotifications,
    disablePushSubscription,
    sendTestNotification,
    notifyNewReports,
  };
}
