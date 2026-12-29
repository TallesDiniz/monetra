// Minimal pass-through Service Worker for Monetra PWA installability (Android/iOS/Desktop).
// Does not cache API responses to keep financial data always fresh and consistent.
self.addEventListener('install', () => {
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(self.clients.claim());
});

self.addEventListener('fetch', (event) => {
  // Network pass-through so all API calls and auth cookies behave normally
  event.respondWith(fetch(event.request));
});
