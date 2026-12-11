const CACHE_NAME = 'g1000-shell-v5';
const SHELL_ASSETS = [
  'index.html',
  'fighter.html',
  'manifest.json',
  'manifest-fighter.json',
  'vendor/leaflet.js',
  'vendor/leaflet.css',
  'icons/icon-192.png',
  'icons/icon-512.png',
  'icons/icon-fighter-192.png',
  'icons/icon-fighter-512.png'
];

self.addEventListener('install', (e) => {
  e.waitUntil(caches.open(CACHE_NAME).then((cache) => cache.addAll(SHELL_ASSETS)));
  self.skipWaiting();
});

self.addEventListener('activate', (e) => {
  e.waitUntil(
    caches.keys().then((names) =>
      Promise.all(names.filter((n) => n !== CACHE_NAME).map((n) => caches.delete(n)))
    ).then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (e) => {
  const url = new URL(e.request.url);
  if (e.request.method !== 'GET' || url.origin !== self.location.origin) return;
  if (!SHELL_ASSETS.some((path) => url.pathname.endsWith(path))) return;

  e.respondWith(
    caches.match(e.request).then((cached) => {
      const network = fetch(e.request).then((res) => {
        caches.open(CACHE_NAME).then((cache) => cache.put(e.request, res.clone()));
        return res;
      }).catch(() => cached);
      return cached || network;
    })
  );
});
