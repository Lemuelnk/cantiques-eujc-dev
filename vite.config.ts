import tailwindcss from '@tailwindcss/vite';
import react from '@vitejs/plugin-react';
import fs from 'fs';
import path from 'path';
import {defineConfig} from 'vite';
import {VitePWA} from 'vite-plugin-pwa';

export default defineConfig(() => {
  return {
    plugins: [
      react(),
      tailwindcss(),
      VitePWA({
        registerType: 'autoUpdate',
        includeAssets: [
          'favicon.svg',
          'favicon-16x16.png',
          'favicon-32x32.png',
          'apple-touch-icon.png',
          'assets/logo/logo-cantiques-eujc.svg',
          'assets/logo/logo-cantiques-eujc-dark.svg',
        ],
        manifest: {
          id: '/',
          name: 'Cantiques EUJC — Le recueil dans votre poche',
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
              handler: 'NetworkFirst',
              options: {
                // Always prefer the deployed corpus when online; retain a cache fallback for offline reading.
                cacheName: 'cantiques-canonical-v3',
                networkTimeoutSeconds: 4,
                fetchOptions: {cache: 'no-store'},
                expiration: {
                  maxEntries: 50,
                  maxAgeSeconds: 60 * 60 * 24 * 30,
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
          ],
        },
        devOptions: {
          enabled: true,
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
          const adminHtmlPath = path.resolve(__dirname, 'dist/admin/index.html');
          if (fs.existsSync(adminHtmlPath)) {
            const raw = fs.readFileSync(adminHtmlPath, 'utf8');
            const cleaned = raw.replace(/<link\s+rel="manifest"\s+href="\/manifest\.webmanifest"\s*\/?>/gi, '');
            if (cleaned !== raw) {
              fs.writeFileSync(adminHtmlPath, cleaned, 'utf8');
            }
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
          const distDir = path.resolve(__dirname, 'dist');
          const srcAssets = path.resolve(__dirname, 'src/assets');
          const distAssets = path.resolve(distDir, 'src/assets');
          if (fs.existsSync(distDir) && fs.existsSync(srcAssets)) {
            fs.cpSync(srcAssets, distAssets, {recursive: true, force: true});
          }
        },
      },
    ],
    build: {
      rollupOptions: {
        input: {
          main: path.resolve(__dirname, 'index.html'),
          admin: path.resolve(__dirname, 'admin/index.html'),
        },
      },
    },
    resolve: {
      alias: {
        '@': path.resolve(__dirname, '.'),
      },
    },
    server: {
      hmr: process.env.DISABLE_HMR !== 'true',
      watch: process.env.DISABLE_HMR === 'true' ? null : {},
    },
  };
});
