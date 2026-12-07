// Offline support: every lesson, model, song and rhyme is generated from these files,
// so caching them makes all 26 lessons available without internet.
// Network-first (always fresh when online), falling back to the cache when offline.
const CACHE = 'akshara-thota-v2';
const FILES = [
  './', './index.html', './css/app.css', './manifest.webmanifest', './icons/icon.svg',
  './js/main.js', './js/engine.js', './js/stage.js', './js/characters.js', './js/objects.js',
  './js/data.js', './js/audio.js', './js/speech.js', './js/store.js', './js/trace.js', './js/fx.js',
];
self.addEventListener('install', e => { e.waitUntil(caches.open(CACHE).then(c => c.addAll(FILES)).then(() => self.skipWaiting())); });
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', e => {
  if (e.request.method !== 'GET' || new URL(e.request.url).origin !== location.origin) return;
  e.respondWith(fetch(e.request).then(res => {
    if (res.ok) { const copy = res.clone(); caches.open(CACHE).then(c => c.put(e.request, copy)); }
    return res;
  }).catch(() => caches.match(e.request, { ignoreSearch: true }).then(hit => hit || caches.match('./index.html'))));
});
