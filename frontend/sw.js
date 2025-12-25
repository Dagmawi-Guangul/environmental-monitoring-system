// Service Worker for Environmental Monitoring System PWA
// Provides offline support and caching

const CACHE_NAME = 'env-monitor-v1';
const STATIC_CACHE = 'env-monitor-static-v1';
const DYNAMIC_CACHE = 'env-monitor-dynamic-v1';
const API_CACHE = 'env-monitor-api-v1';

// Files to cache immediately on install
const STATIC_ASSETS = [
    '/',
    '/index.html',
    '/css/variables.css',
    '/css/reset.css',
    '/css/styles.css',
    '/css/dashboard.css',
    '/css/components.css',
    '/css/responsive.css',
    '/js/config.js',
    '/js/app.js',
    '/js/modules/AuthService.js',
    '/js/modules/DataService.js',
    '/js/modules/WebSocketClient.js',
    '/js/modules/ChartManager.js',
    '/js/modules/MapController.js',
    '/js/modules/NotificationSystem.js',
    '/js/modules/StateManager.js',
    '/manifest.json'
];

// External resources to cache
const EXTERNAL_ASSETS = [
    'https://cdn.jsdelivr.net/npm/chart.js@4.4.0/dist/chart.umd.min.js',
    'https://unpkg.com/leaflet@1.9.4/dist/leaflet.css',
    'https://unpkg.com/leaflet@1.9.4/dist/leaflet.js',
    'https://unpkg.com/leaflet.heat@0.2.0/dist/leaflet-heat.js',
    'https://unpkg.com/leaflet.markercluster@1.4.1/dist/MarkerCluster.css',
    'https://unpkg.com/leaflet.markercluster@1.4.1/dist/MarkerCluster.Default.css',
    'https://unpkg.com/leaflet.markercluster@1.4.1/dist/leaflet.markercluster.js',
    'https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css',
    'https://cdn.jsdelivr.net/npm/sockjs-client@1/dist/sockjs.min.js',
    'https://cdn.jsdelivr.net/npm/stompjs@2.3.3/lib/stomp.min.js'
];

// API endpoints that can be cached
const CACHEABLE_API_PATTERNS = [
    /\/api\/v1\/sensors$/,
    /\/api\/v1\/sensors\/\d+$/,
    /\/api\/v1\/sensors\/stats$/,
    /\/api\/v1\/alerts\/stats$/,
    /\/api\/v1\/aggregations\/sensor\/\d+\/summary/
];

// Install event - cache static assets
self.addEventListener('install', (event) => {
    console.log('[SW] Installing service worker...');

    event.waitUntil(
        Promise.all([
            // Cache static assets
            caches.open(STATIC_CACHE).then((cache) => {
                console.log('[SW] Caching static assets');
                return cache.addAll(STATIC_ASSETS).catch((err) => {
                    console.warn('[SW] Some static assets failed to cache:', err);
                });
            }),
            // Cache external assets
            caches.open(STATIC_CACHE).then((cache) => {
                console.log('[SW] Caching external assets');
                return Promise.all(
                    EXTERNAL_ASSETS.map((url) =>
                        cache.add(url).catch((err) => {
                            console.warn('[SW] Failed to cache:', url, err);
                        })
                    )
                );
            })
        ]).then(() => {
            console.log('[SW] Installation complete');
            return self.skipWaiting();
        })
    );
});

// Activate event - clean up old caches
self.addEventListener('activate', (event) => {
    console.log('[SW] Activating service worker...');

    event.waitUntil(
        caches.keys().then((cacheNames) => {
            return Promise.all(
                cacheNames
                    .filter((name) => {
                        return name.startsWith('env-monitor-') &&
                               name !== STATIC_CACHE &&
                               name !== DYNAMIC_CACHE &&
                               name !== API_CACHE;
                    })
                    .map((name) => {
                        console.log('[SW] Deleting old cache:', name);
                        return caches.delete(name);
                    })
            );
        }).then(() => {
            console.log('[SW] Activation complete');
            return self.clients.claim();
        })
    );
});

// Fetch event - serve from cache, fallback to network
self.addEventListener('fetch', (event) => {
    const { request } = event;
    const url = new URL(request.url);

    // Skip non-GET requests
    if (request.method !== 'GET') {
        return;
    }

    // Skip WebSocket and authentication requests
    if (url.pathname.includes('/ws') ||
        url.pathname.includes('/api/v1/auth/login') ||
        url.pathname.includes('/api/v1/auth/refresh')) {
        return;
    }

    // Handle API requests
    if (url.pathname.startsWith('/api/')) {
        event.respondWith(handleApiRequest(request));
        return;
    }

    // Handle static assets
    event.respondWith(handleStaticRequest(request));
});

// Handle API requests with network-first strategy
async function handleApiRequest(request) {
    const url = new URL(request.url);

    // Check if this API response can be cached
    const isCacheable = CACHEABLE_API_PATTERNS.some((pattern) =>
        pattern.test(url.pathname)
    );

    try {
        // Try network first
        const networkResponse = await fetch(request);

        // Cache successful GET responses for cacheable endpoints
        if (networkResponse.ok && isCacheable) {
            const cache = await caches.open(API_CACHE);
            cache.put(request, networkResponse.clone());
        }

        return networkResponse;
    } catch (error) {
        console.log('[SW] Network failed for API:', url.pathname);

        // Try cache fallback
        const cachedResponse = await caches.match(request);
        if (cachedResponse) {
            console.log('[SW] Serving API from cache:', url.pathname);
            return cachedResponse;
        }

        // Return offline response for API
        return new Response(
            JSON.stringify({
                error: 'Offline',
                message: 'No cached data available. Please check your connection.'
            }),
            {
                status: 503,
                headers: { 'Content-Type': 'application/json' }
            }
        );
    }
}

// Handle static assets with cache-first strategy
async function handleStaticRequest(request) {
    // Try cache first
    const cachedResponse = await caches.match(request);
    if (cachedResponse) {
        // Return cache and update in background (stale-while-revalidate)
        updateCache(request);
        return cachedResponse;
    }

    try {
        // Network fallback
        const networkResponse = await fetch(request);

        // Cache successful responses
        if (networkResponse.ok) {
            const cache = await caches.open(DYNAMIC_CACHE);
            cache.put(request, networkResponse.clone());
        }

        return networkResponse;
    } catch (error) {
        console.log('[SW] Network failed for:', request.url);

        // Return offline page for navigation requests
        if (request.mode === 'navigate') {
            return caches.match('/index.html');
        }

        // Return placeholder for images
        if (request.destination === 'image') {
            return new Response(
                '<svg xmlns="http://www.w3.org/2000/svg" width="200" height="200"><rect fill="#ddd" width="200" height="200"/><text fill="#999" x="50%" y="50%" text-anchor="middle" dy=".3em">Offline</text></svg>',
                { headers: { 'Content-Type': 'image/svg+xml' } }
            );
        }

        return new Response('Offline', { status: 503 });
    }
}

// Update cache in background
async function updateCache(request) {
    try {
        const networkResponse = await fetch(request);
        if (networkResponse.ok) {
            const cache = await caches.open(DYNAMIC_CACHE);
            cache.put(request, networkResponse);
        }
    } catch (error) {
        // Silently fail - we already have cached version
    }
}

// Handle push notifications
self.addEventListener('push', (event) => {
    console.log('[SW] Push notification received');

    let data = { title: 'Environmental Monitor', body: 'New update available' };

    if (event.data) {
        try {
            data = event.data.json();
        } catch (e) {
            data.body = event.data.text();
        }
    }

    const options = {
        body: data.body,
        icon: '/assets/icons/icon-192.png',
        badge: '/assets/icons/badge-72.png',
        vibrate: [100, 50, 100],
        data: {
            url: data.url || '/',
            dateOfArrival: Date.now()
        },
        actions: [
            { action: 'view', title: 'View' },
            { action: 'dismiss', title: 'Dismiss' }
        ]
    };

    event.waitUntil(
        self.registration.showNotification(data.title, options)
    );
});

// Handle notification clicks
self.addEventListener('notificationclick', (event) => {
    console.log('[SW] Notification clicked:', event.action);

    event.notification.close();

    if (event.action === 'dismiss') {
        return;
    }

    event.waitUntil(
        clients.matchAll({ type: 'window', includeUncontrolled: true })
            .then((clientList) => {
                // Focus existing window if available
                for (const client of clientList) {
                    if (client.url.includes(self.location.origin) && 'focus' in client) {
                        client.navigate(event.notification.data.url);
                        return client.focus();
                    }
                }
                // Open new window
                if (clients.openWindow) {
                    return clients.openWindow(event.notification.data.url);
                }
            })
    );
});

// Background sync for offline data submission
self.addEventListener('sync', (event) => {
    console.log('[SW] Background sync:', event.tag);

    if (event.tag === 'sync-sensor-data') {
        event.waitUntil(syncSensorData());
    }
});

// Sync queued sensor data when back online
async function syncSensorData() {
    try {
        // Get queued data from IndexedDB
        const db = await openDatabase();
        const tx = db.transaction('pending-data', 'readonly');
        const store = tx.objectStore('pending-data');
        const pendingData = await store.getAll();

        for (const data of pendingData) {
            try {
                const response = await fetch(data.url, {
                    method: 'POST',
                    headers: data.headers,
                    body: JSON.stringify(data.body)
                });

                if (response.ok) {
                    // Remove from queue
                    const deleteTx = db.transaction('pending-data', 'readwrite');
                    await deleteTx.objectStore('pending-data').delete(data.id);
                }
            } catch (error) {
                console.error('[SW] Failed to sync data:', error);
            }
        }
    } catch (error) {
        console.error('[SW] Background sync failed:', error);
    }
}

// Open IndexedDB for offline data storage
function openDatabase() {
    return new Promise((resolve, reject) => {
        const request = indexedDB.open('env-monitor-offline', 1);

        request.onerror = () => reject(request.error);
        request.onsuccess = () => resolve(request.result);

        request.onupgradeneeded = (event) => {
            const db = event.target.result;
            if (!db.objectStoreNames.contains('pending-data')) {
                db.createObjectStore('pending-data', { keyPath: 'id', autoIncrement: true });
            }
        };
    });
}

console.log('[SW] Service Worker loaded');
