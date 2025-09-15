// Lightweight service worker via Workbox would be better; placeholder for offline shell.
self.addEventListener('install', (e) => { self.skipWaiting() })
self.addEventListener('activate', (e) => { self.clients.claim() })
