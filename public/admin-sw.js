const ADMIN_CACHE_VERSION = '__ADMIN_SW_VERSION__';
const ADMIN_CACHE_NAME = `cantiques-eujc-admin-${ADMIN_CACHE_VERSION}`;
const ADMIN_PRECACHE_URLS = [
  '/admin/',
  '/admin/index.html',
  '/theme-init.js',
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

  // Content-hashed Vite assets under /assets/: immutable cache-first
  if (url.pathname.startsWith('/assets/') && /\.(?:js|css|woff2)$/i.test(url.pathname)) {
    event.respondWith(
      caches.match(request).then((cached) => {
        if (cached) return cached;
        return fetch(request).then((response) => {
          if (response && response.ok) {
            const copy = response.clone();
            caches.open(ADMIN_CACHE_NAME).then((cache) => cache.put(request, copy)).catch(() => {});
          }
          return response;
        });
      }),
    );
    return;
  }

  // Unhashed Admin icons, manifest, and /theme-init.js: network-first with cache fallback
  if (
    url.pathname === '/theme-init.js' ||
    url.pathname.startsWith('/admin-') ||
    /\.(?:js|css|png|svg|ico|woff2|webmanifest)$/i.test(url.pathname)
  ) {
    event.respondWith(
      fetch(request)
        .then((response) => {
          if (response && response.ok) {
            const copy = response.clone();
            caches.open(ADMIN_CACHE_NAME).then((cache) => cache.put(request, copy)).catch(() => {});
          }
          return response;
        })
        .catch(async () => (await caches.match(request)) || Response.error()),
    );
  }
});

function sanitizeAdminNotificationUrl(rawUrl) {
  try {
    const parsed = new URL(String(rawUrl || '/admin/'), self.location.origin);
    if (
      parsed.origin === self.location.origin &&
      (parsed.pathname === '/admin' || parsed.pathname.startsWith('/admin/'))
    ) {
      return `${parsed.pathname}${parsed.search}${parsed.hash}`;
    }
  } catch {
    // Fallback below
  }
  return '/admin/';
}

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
      : 'Nouveau signalement - Cantiques EUJC');

  const bodyParts = [];
  if (payload.type) bodyParts.push(`[${payload.type}]`);
  if (payload.body) bodyParts.push(payload.body);
  else if (payload.message) bodyParts.push(payload.message);
  else bodyParts.push('Un nouveau signalement attend votre modération.');

  const targetUrl = sanitizeAdminNotificationUrl(
    payload.url ||
      (reportId ? `/admin/?report=${encodeURIComponent(String(reportId))}` : '/admin/'),
  );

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
  const targetUrl = sanitizeAdminNotificationUrl(data.url);
  const reportId = data.reportId ? String(data.reportId) : null;

  event.waitUntil(
    self.clients
      .matchAll({type: 'window', includeUncontrolled: true})
      .then(async (windowClients) => {
        for (const client of windowClients) {
          try {
            const clientParsed = new URL(client.url);
            if (
              clientParsed.origin === self.location.origin &&
              (clientParsed.pathname === '/admin' || clientParsed.pathname.startsWith('/admin/'))
            ) {
              client.postMessage({
                type: 'ADMIN_OPEN_REPORT',
                reportId,
                url: targetUrl,
              });
              if ('focus' in client) {
                return client.focus();
              }
            }
          } catch {
            // Ignore malformed client URL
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
