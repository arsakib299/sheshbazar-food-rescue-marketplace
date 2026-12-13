/* SheshBazar service worker: makes the site installable, shows a friendly page when the phone is offline, and
   displays push notifications. Pages are never cached (prices, stock and pickup codes must always be live); only
   the offline page and its stylesheet are kept. */
'use strict';
var CACHE = 'sb-offline-v3';
var OFFLINE = '/offline.html';
var OFFLINE_ASSETS = ['/assets/css/sheshbazar.css', '/assets/img/icon-192.png'];

self.addEventListener('install', function (event) {
  event.waitUntil(caches.open(CACHE).then(function (c) {
    return c.addAll([OFFLINE].concat(OFFLINE_ASSETS));
  }));
  self.skipWaiting();
});

self.addEventListener('activate', function (event) {
  event.waitUntil(caches.keys().then(function (keys) {
    return Promise.all(keys.filter(function (k) { return k !== CACHE; }).map(function (k) { return caches.delete(k); }));
  }).then(function () { return self.clients.claim(); }));
});

self.addEventListener('fetch', function (event) {
  if (event.request.mode !== 'navigate') {
    // The offline page's own stylesheet and logo (asked for without ?v=...) come from the cache when the network fails.
    var url = new URL(event.request.url);
    if (url.origin === self.location.origin && !url.search && OFFLINE_ASSETS.indexOf(url.pathname) >= 0) {
      event.respondWith(fetch(event.request).catch(function () { return caches.match(url.pathname); }));
    }
    return;
  }
  event.respondWith(fetch(event.request).catch(function () { return caches.match(OFFLINE); }));
});

self.addEventListener('push', function (event) {
  var data = {};
  try { data = event.data ? event.data.json() : {}; } catch (e) { data = { body: event.data ? event.data.text() : '' }; }
  var url = typeof data.url === 'string' && data.url.charAt(0) === '/' && data.url.charAt(1) !== '/' ? data.url : '/account/notifications';
  event.waitUntil(self.registration.showNotification(data.title || 'SheshBazar', {
    body: data.body || '',
    icon: '/assets/img/icon-192.png',
    badge: '/assets/img/icon-192.png',
    data: { url: url },
    lang: data.title === 'শেষবাজার' ? 'bn' : 'en'
  }));
});

self.addEventListener('notificationclick', function (event) {
  event.notification.close();
  var target = new URL(event.notification.data && event.notification.data.url || '/', self.location.origin).href;
  event.waitUntil(self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then(function (list) {
    for (var i = 0; i < list.length; i++) {
      if (list[i].url === target && 'focus' in list[i]) { return list[i].focus(); }
    }
    return self.clients.openWindow(target);
  }));
});
