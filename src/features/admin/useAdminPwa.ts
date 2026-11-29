import {useCallback, useEffect, useState} from 'react';
import type {AdminReport} from '../../services/adminReportService';
import {
  registerAdminPushSubscription,
  unregisterAdminPushSubscription,
} from '../../services/adminReportService';

export type PushServerStatus = 'idle' | 'synced' | 'backend_missing' | 'no_vapid' | 'error';

const AUTO_POLL_STORAGE_KEY = 'cantiques-eujc-admin-auto-poll';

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
          const existing = await readyReg.pushManager.getSubscription();
          if (active) {
            setSubscription(existing);
            if (existing) {
              setPushStatus((prev) => (prev === 'idle' ? 'synced' : prev));
            }
          }
        }
      } catch (err) {
        if (active) {
          console.warn('[Admin PWA] Service Worker registration skipped:', err);
        }
      }
    };

    void registerAdminSw();
    return () => {
      active = false;
    };
  }, []);

  // Re-sync existing browser push subscription when admin logs in with token
  useEffect(() => {
    if (!adminToken || !subscription) return;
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
  }, [adminToken, subscription]);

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
  }, [adminToken, notificationsSupported, pushStatus, swRegistration, vapidPublicKey]);

  const disablePushSubscription = useCallback(async () => {
    if (!subscription) return;
    setBusy(true);
    setErrorMessage(null);
    try {
      const endpoint = subscription.endpoint;
      await subscription.unsubscribe();
      setSubscription(null);
      if (adminToken) {
        await unregisterAdminPushSubscription(adminToken, endpoint);
      }
      setPushStatus(vapidPublicKey ? 'idle' : 'no_vapid');
    } catch (err) {
      setErrorMessage(
        err instanceof Error ? err.message : 'Désinscription push impossible.',
      );
    } finally {
      setBusy(false);
    }
  }, [adminToken, subscription, vapidPublicKey]);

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
