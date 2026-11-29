const ADMIN_CACHE_NAME = 'cantiques-eujc-admin-v1';
const ADMIN_PRECACHE_URLS = [
  '/admin/',
  '/admin/index.html',
  '/admin-manifest.webmanifest',
  '/admin-favicon.svg',
  '/admin-pwa-192x192.png',
  '/admin-pwa-512x512.png',
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches
      .open(ADMIN_CACHE_NAME)
      .then((cache) => cache.addAll(ADMIN_PRECACHE_URLS).catch(() => {}))
      .then(() => self.skipWaiting()),
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) =>
        Promise.all(
          keys
            .filter((k) => k.startsWith('cantiques-eujc-admin-') && k !== ADMIN_CACHE_NAME)
            .map((k) => caches.delete(k)),
        ),
      )
      .then(() => self.clients.claim()),
  );
});

self.addEventListener('fetch', (event) => {
  const {request} = event;
  if (request.method !== 'GET') return;

  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return;
  if (url.pathname.startsWith('/api/')) return;

  // Navigation requests under /admin/: network-first with cached shell fallback
  if (request.mode === 'navigate' && url.pathname.startsWith('/admin')) {
    event.respondWith(
      fetch(request)
        .then((response) => {
          if (response && response.ok) {
            const copy = response.clone();
            caches.open(ADMIN_CACHE_NAME).then((cache) => cache.put(request, copy)).catch(() => {});
          }
          return response;
        })
        .catch(async () => {
          const cached =
            (await caches.match(request)) ||
            (await caches.match('/admin/index.html')) ||
            (await caches.match('/admin/'));
          return cached || Response.error();
        }),
    );
    return;
  }

  // Same-origin static assets used by Admin shell
  if (
    url.pathname.startsWith('/assets/') ||
    url.pathname.startsWith('/admin-') ||
    /\.(?:js|css|png|svg|ico|woff2)$/i.test(url.pathname)
  ) {
    event.respondWith(
      caches.match(request).then((cached) => {
        const networkFetch = fetch(request)
          .then((response) => {
            if (response && response.ok) {
              const copy = response.clone();
              caches.open(ADMIN_CACHE_NAME).then((cache) => cache.put(request, copy)).catch(() => {});
            }
            return response;
          })
          .catch(() => cached);

        return cached || networkFetch;
      }),
    );
  }
});

self.addEventListener('push', (event) => {
  let payload = {};
  if (event.data) {
    try {
      payload = event.data.json();
    } catch {
      payload = {body: event.data.text()};
    }
  }

  const reportId = payload.reportId || payload.id || null;
  const title =
    payload.title ||
    (payload.cantiqueTitle
      ? `Signalement : ${payload.cantiqueTitle}`
      : 'Nouveau signalement — Cantiques EUJC');

  const bodyParts = [];
  if (payload.type) bodyParts.push(`[${payload.type}]`);
  if (payload.body) bodyParts.push(payload.body);
  else if (payload.message) bodyParts.push(payload.message);
  else bodyParts.push('Un nouveau signalement attend votre modération.');

  const targetUrl =
    payload.url ||
    (reportId ? `/admin/?report=${encodeURIComponent(String(reportId))}` : '/admin/');

  const options = {
    body: bodyParts.join(' ').slice(0, 220),
    icon: '/admin-pwa-192x192.png',
    badge: '/admin-pwa-192x192.png',
    tag: reportId ? `eujc-report-${reportId}` : 'eujc-admin-report',
    renotify: true,
    vibrate: [150, 75, 150],
    data: {
      url: targetUrl,
      reportId: reportId ? String(reportId) : null,
    },
  };

  event.waitUntil(self.registration.showNotification(title, options));
});

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const data = event.notification.data || {};
  const targetUrl = data.url || '/admin/';
  const reportId = data.reportId || null;

  event.waitUntil(
    self.clients
      .matchAll({type: 'window', includeUncontrolled: true})
      .then(async (windowClients) => {
        for (const client of windowClients) {
          if (client.url.includes('/admin')) {
            client.postMessage({
              type: 'ADMIN_OPEN_REPORT',
              reportId,
              url: targetUrl,
            });
            if ('focus' in client) {
              return client.focus();
            }
          }
        }
        if (self.clients.openWindow) {
          return self.clients.openWindow(targetUrl);
        }
        return undefined;
      }),
  );
});

self.addEventListener('message', (event) => {
  if (event.data && event.data.type === 'SKIP_WAITING') {
    self.skipWaiting();
  }
});
