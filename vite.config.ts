import tailwindcss from '@tailwindcss/vite';
import react from '@vitejs/plugin-react';
import crypto from 'crypto';
import fs from 'fs';
import path from 'path';
import {defineConfig} from 'vite';
import {VitePWA} from 'vite-plugin-pwa';

const ROOT_DIR = import.meta.dirname;

export default defineConfig(() => {
  return {
    plugins: [
      react(),
      tailwindcss(),
      VitePWA({
        registerType: 'autoUpdate',
        includeAssets: [
          'theme-init.js',
          'favicon.svg',
          'favicon-16x16.png',
          'favicon-32x32.png',
          'apple-touch-icon.png',
          'assets/logo/logo-cantiques-eujc.svg',
          'assets/logo/logo-cantiques-eujc-dark.svg',
        ],
        manifest: {
          id: '/',
          name: 'Cantiques EUJC - Le recueil dans votre poche',
          short_name: 'Cantiques EUJC',
          description:
            'Recueil numérique multilingue des cantiques de l’Église Universelle de Jésus-Christ (Tshiluba, Swahili, Lingala, Français).',
          lang: 'fr',
          theme_color: '#16428B',
          background_color: '#F7F8FB',
          display: 'standalone',
          orientation: 'any',
          start_url: '/',
          scope: '/',
          categories: ['books', 'music', 'education'],
          icons: [
            {
              src: '/pwa-192x192.png',
              sizes: '192x192',
              type: 'image/png',
              purpose: 'any',
            },
            {
              src: '/pwa-512x512.png',
              sizes: '512x512',
              type: 'image/png',
              purpose: 'any',
            },
            {
              src: '/pwa-maskable-512x512.png',
              sizes: '512x512',
              type: 'image/png',
              purpose: 'maskable',
            },
          ],
        },
        workbox: {
          maximumFileSizeToCacheInBytes: 5 * 1024 * 1024,
          globPatterns: ['**/*.{js,css,html,ico,png,svg,jpg,woff2}', 'data/*.json'],
          navigateFallback: '/index.html',
          navigateFallbackDenylist: [
            /^\/api\//,
            /^\/data\//,
            /^\/admin(?:\/|$)/,
            /^\/admin-sw\.js$/,
            /^\/admin-manifest\.webmanifest$/,
          ],
          globIgnores: [
            '**/assets/aistudio/**',
            '**/assets/share/sources/**',
            '**/assets/share/themes/**',
            '**/assets/cantiques-eujc/**',
            '**/og-image.png',
            '**/admin/**',
            '**/admin-sw.js',
            '**/admin-manifest.webmanifest',
          ],
          runtimeCaching: [
            {
              urlPattern: /\/data\/canonical\/.*\.json$/i,
              handler: 'StaleWhileRevalidate',
              options: {
                cacheName: 'cantiques-canonical-v2',
                expiration: {
                  maxEntries: 50,
                  maxAgeSeconds: 60 * 60 * 24 * 90,
                },
                cacheableResponse: {statuses: [0, 200]},
              },
            },
            {
              urlPattern: /\/assets\/share\/.*\.(?:jpg|jpeg|png|svg)$/i,
              handler: 'CacheFirst',
              options: {
                cacheName: 'cantiques-share-assets-v2',
                expiration: {
                  maxEntries: 40,
                  maxAgeSeconds: 60 * 60 * 24 * 60,
                },
                cacheableResponse: {statuses: [0, 200]},
              },
            },
            {
              urlPattern: /^https:\/\/fonts\.(?:googleapis|gstatic)\.com\/.*/i,
              handler: 'CacheFirst',
              options: {
                cacheName: 'google-fonts-cache',
                expiration: {
                  maxEntries: 20,
                  maxAgeSeconds: 60 * 60 * 24 * 365,
                },
                cacheableResponse: {statuses: [0, 200]},
              },
            },
            {
              urlPattern: /^https:\/\/audio\.lnk-studio\.com\/.*/i,
              handler: 'CacheFirst',
              options: {
                cacheName: 'cantiques-audio-stream-v1',
                rangeRequests: true,
                expiration: {
                  maxEntries: 60,
                  maxAgeSeconds: 60 * 60 * 24 * 90,
                },
                cacheableResponse: {statuses: [0, 200]},
              },
            },
          ],
        },
        devOptions: {
          enabled: process.env.DISABLE_HMR !== 'true',
          type: 'module',
        },
      }),
      {
        name: 'admin-pwa-isolation',
        configureServer(server) {
          server.middlewares.use((req, res, next) => {
            if (req.url === '/admin') {
              res.statusCode = 302;
              res.setHeader('Location', '/admin/');
              res.end();
              return;
            }
            next();
          });
        },
        transformIndexHtml: {
          order: 'post',
          handler(html, ctx) {
            if (ctx.filename.replace(/\\/g, '/').endsWith('/admin/index.html')) {
              return html.replace(/<link\s+rel="manifest"\s+href="\/manifest\.webmanifest"\s*\/?>/gi, '');
            }
            return html;
          },
        },
        closeBundle(error?: Error): void {
          if (error) return;
          const adminHtmlPath = path.resolve(ROOT_DIR, 'dist/admin/index.html');
          let adminHtml = '';
          if (fs.existsSync(adminHtmlPath)) {
            const raw = fs.readFileSync(adminHtmlPath, 'utf8');
            const cleaned = raw.replace(/<link\s+rel="manifest"\s+href="\/manifest\.webmanifest"\s*\/?>/gi, '');
            if (cleaned !== raw) {
              fs.writeFileSync(adminHtmlPath, cleaned, 'utf8');
            }
            adminHtml = cleaned;
          }

          const adminSwPath = path.resolve(ROOT_DIR, 'dist/admin-sw.js');
          if (fs.existsSync(adminSwPath)) {
            const swRaw = fs.readFileSync(adminSwPath, 'utf8');
            const themeInitPath = path.resolve(ROOT_DIR, 'dist/theme-init.js');
            const themeInit = fs.existsSync(themeInitPath) ? fs.readFileSync(themeInitPath, 'utf8') : '';
            const buildHash = crypto
              .createHash('sha256')
              .update(adminHtml)
              .update(themeInit)
              .update(swRaw)
              .digest('hex')
              .slice(0, 10);
            fs.writeFileSync(adminSwPath, swRaw.replace('__ADMIN_SW_VERSION__', buildHash), 'utf8');
          }
        },
      },
      {
        name: 'copy-unbundled-src-assets',
        apply: 'build',
        closeBundle(error?: Error): void {
          if (error) {
            return;
          }
          const distDir = path.resolve(ROOT_DIR, 'dist');
          const srcAssets = path.resolve(ROOT_DIR, 'src/assets');
          const distAssets = path.resolve(distDir, 'src/assets');
          if (fs.existsSync(distDir) && fs.existsSync(srcAssets)) {
            fs.cpSync(srcAssets, distAssets, {recursive: true, force: true});
          }
        },
      },
      {
        name: 'seo-staging-noindex',
        apply: 'build',
        closeBundle(error?: Error): void {
          if (error) return;
          const cfBranch = process.env.CF_PAGES_BRANCH?.trim();
          const isStagingOrDev =
            process.env.VITE_APP_ENV === 'development' ||
            (Boolean(cfBranch) && cfBranch !== 'main');
          if (!isStagingOrDev) return;

          const distDir = path.resolve(ROOT_DIR, 'dist');
          if (!fs.existsSync(distDir)) return;

          fs.writeFileSync(
            path.join(distDir, 'robots.txt'),
            'User-agent: *\nDisallow: /\n',
            'utf8',
          );
          fs.rmSync(path.join(distDir, 'sitemap.xml'), {force: true});

          const headersPath = path.join(distDir, '_headers');
          if (fs.existsSync(headersPath)) {
            const raw = fs.readFileSync(headersPath, 'utf8');
            const updated = raw.replace(
              /^(\/\*\r?\n)(  X-Content-Type-Options:)/m,
              '$1  X-Robots-Tag: noindex, nofollow\n$2',
            );
            if (updated !== raw) {
              fs.writeFileSync(headersPath, updated, 'utf8');
            }
          }
        },
      },
      {
        name: 'disable-hmr-client-guard',
        apply: 'serve',
        configureServer(server) {
          if (process.env.DISABLE_HMR !== 'true') return;
          const noHmrClientCode = `
const sheetsMap = new Map();
export function updateStyle(id, content) {
  let style = sheetsMap.get(id);
  if (!style) {
    style = document.createElement('style');
    style.setAttribute('type', 'text/css');
    style.setAttribute('data-vite-dev-id', id);
    style.textContent = content;
    document.head.appendChild(style);
  } else if (style.textContent !== content) {
    style.textContent = content;
  }
  sheetsMap.set(id, style);
}
export function removeStyle(id) {
  document.querySelectorAll('link[rel="stylesheet"][data-vite-dev-id="' + CSS.escape(id) + '"]').forEach((el) => el.remove());
  const style = sheetsMap.get(id);
  if (style && style.parentNode) {
    style.parentNode.removeChild(style);
  }
  sheetsMap.delete(id);
}
export function createHotContext() {
  const noop = () => {};
  return {
    data: {},
    accept: noop,
    acceptExports: noop,
    dispose: noop,
    prune: noop,
    decline: noop,
    invalidate: noop,
    on: noop,
    off: noop,
    send: noop,
  };
}
export function injectQuery(url, queryToInject) {
  if (!url || (url[0] !== '.' && url[0] !== '/')) return url;
  const pathname = url.replace(/[?#].*$/, '');
  const parsed = new URL(url, 'http://vite.dev');
  return pathname + '?' + queryToInject + (parsed.search ? '&' + parsed.search.slice(1) : '') + (parsed.hash || '');
}
export class ErrorOverlay extends HTMLElement {}
`;
          server.middlewares.use((req, res, next) => {
            const url = req.url || '';
            if (url === '/@vite/client' || url.startsWith('/@vite/client?')) {
              res.statusCode = 200;
              res.setHeader('Content-Type', 'application/javascript; charset=utf-8');
              res.setHeader('Cache-Control', 'no-store');
              res.end(noHmrClientCode);
              return;
            }
            next();
          });
        },
      },
    ],
    build: {
      rollupOptions: {
        input: {
          main: path.resolve(ROOT_DIR, 'index.html'),
          admin: path.resolve(ROOT_DIR, 'admin/index.html'),
        },
      },
    },
    resolve: {
      alias: {
        '@': ROOT_DIR,
      },
    },
    server: {
      hmr: process.env.DISABLE_HMR !== 'true',
      ws: process.env.DISABLE_HMR === 'true' ? false : undefined,
      watch: process.env.DISABLE_HMR === 'true' ? null : {},
    },
  };
});
