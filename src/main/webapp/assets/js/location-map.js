/* SheshBazar location picker: OpenStreetMap + Leaflet, place search, draggable pin, current location,
   nearby pickup zones and shops. Progressive enhancement: the zone list on the page works without it.
   All geocoder/server text is inserted with textContent (never innerHTML). */
(function () {
  'use strict';
  var section = document.getElementById('map-section');
  if (!section || typeof L === 'undefined') { return; }
  section.hidden = false;

  var d = section.dataset;
  var api = d.api;
  var lowData = document.documentElement.classList.contains('low-data');
  var DHAKA = [23.7925, 90.4078];
  var hasInitial = d.lat !== '' && d.lon !== '';
  var start = hasInitial ? [Number(d.lat), Number(d.lon)] : DHAKA;

  var el = function (id) { return document.getElementById(id); };
  var status = el('map-status');
  var results = el('place-results');
  var map = null, pin = null, overlay = null;
  var reverseTimer = null, requestSeq = 0;

  function setStatus(text) { status.textContent = text || ''; }

  function getJson(url) {
    return fetch(url, { headers: { Accept: 'application/json' }, credentials: 'same-origin' })
      .then(function (r) { if (!r.ok) { throw new Error('HTTP ' + r.status); } return r.json(); });
  }

  function pinIcon() {
    return L.divIcon({ className: 'map-pin', html: '<i class="bi bi-geo-alt-fill"></i>', iconSize: [36, 36], iconAnchor: [18, 34] });
  }

  function dotIcon(kind, text) {
    var span = document.createElement('span');
    span.className = 'map-dot map-dot-' + kind;
    span.textContent = text || '';
    return L.divIcon({ className: 'map-dot-wrap', html: span.outerHTML, iconSize: [28, 28], iconAnchor: [14, 14] });
  }

  function initMap() {
    if (map) { return; }
    el('load-map').hidden = true;
    map = L.map('map', { scrollWheelZoom: false }).setView(start, hasInitial ? 14 : 12);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      referrerPolicy: 'strict-origin-when-cross-origin',
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
    }).addTo(map);
    overlay = L.layerGroup().addTo(map);
    map.on('click', function (e) { placePin(e.latlng.lat, e.latlng.lng, null); });
    if (hasInitial) { placePin(start[0], start[1], null, true); }
  }

  /** Moves (or creates) the draggable pin and refreshes the address and nearby data. */
  function placePin(lat, lon, knownName, keepZoom) {
    el('pick-lat').value = lat.toFixed(6);
    el('pick-lon').value = lon.toFixed(6);
    el('pick-panel').hidden = false;
    el('pick-name').textContent = knownName || (lat.toFixed(5) + ', ' + lon.toFixed(5));
    el('pick-label').value = knownName || '';
    el('pick-address').textContent = '';
    if (map) {
      if (!pin) {
        pin = L.marker([lat, lon], { draggable: true, icon: pinIcon(), keyboard: true, title: d.tPinhint }).addTo(map);
        pin.on('dragend', function () { var p = pin.getLatLng(); placePin(p.lat, p.lng, null, true); });
      } else {
        pin.setLatLng([lat, lon]);
      }
      if (!keepZoom) { map.setView([lat, lon], Math.max(map.getZoom(), 15)); }
    }
    clearTimeout(reverseTimer);
    var seq = ++requestSeq;
    // Debounced: dragging the pin around must not flood the geocoder.
    reverseTimer = setTimeout(function () { lookUp(lat, lon, knownName, seq); }, 600);
  }

  function lookUp(lat, lon, knownName, seq) {
    var q = '?lat=' + encodeURIComponent(lat.toFixed(6)) + '&lon=' + encodeURIComponent(lon.toFixed(6));
    getJson(api + '/reverse' + q).then(function (r) {
      if (seq !== requestSeq) { return; }
      if (r.error || !r.display_name) { el('pick-address').textContent = d.tAddrfail; return; }
      var a = r.address || {};
      var short = knownName || r.name || [a.road, a.suburb || a.neighbourhood || a.village, a.city || a.town || a.county]
        .filter(Boolean).slice(0, 2).join(', ') || r.display_name.split(',')[0];
      el('pick-name').textContent = short;
      el('pick-label').value = short;
      el('pick-address').textContent = r.display_name;
    }).catch(function () { if (seq === requestSeq) { el('pick-address').textContent = d.tAddrfail; } });
    getJson(api + '/nearby' + q).then(function (n) { if (seq === requestSeq) { showNearby(n); } }).catch(function () {});
  }

  function li(text, sub, onClick, href) {
    var item = document.createElement('li');
    var node = document.createElement(href ? 'a' : (onClick ? 'button' : 'span'));
    if (href) { node.href = href; }
    if (onClick) { node.type = 'button'; node.addEventListener('click', onClick); }
    node.className = onClick || href ? 'map-result' : '';
    var strong = document.createElement('strong');
    strong.textContent = text;
    node.appendChild(strong);
    if (sub) { var s = document.createElement('span'); s.className = 'd-block small text-muted'; s.textContent = sub; node.appendChild(s); }
    item.appendChild(node);
    return item;
  }

  function km(v) { return v < 1 ? Math.round(v * 1000) + ' m' : v.toFixed(1) + ' km'; }

  function showNearby(n) {
    el('nearby').hidden = false;
    el('nearby-shops-h').textContent = d.tShops;
    el('nearby-zones-h').textContent = d.tZones;
    var shops = el('nearby-shops'), zones = el('nearby-zones');
    shops.replaceChildren(); zones.replaceChildren();
    if (overlay) { overlay.clearLayers(); }
    if (!n.shops.length) { shops.appendChild(li(d.tNoshops, null)); }
    n.shops.forEach(function (s) {
      shops.appendChild(li(s.name, km(s.km) + ' · ' + s.deals + ' ' + d.tDeals, null, d.shopUrl + s.id));
      if (overlay) { L.marker([s.lat, s.lon], { icon: dotIcon('shop', String(s.deals)), title: s.name }).addTo(overlay); }
    });
    n.zones.forEach(function (z) {
      zones.appendChild(li(z.name, km(z.km) + (z.locality ? ' · ' + z.locality : ''), function () { placePin(z.lat, z.lon, z.name); }));
      if (overlay) { L.marker([z.lat, z.lon], { icon: dotIcon('zone', ''), title: z.name }).addTo(overlay); }
    });
  }

  el('place-search').addEventListener('submit', function (e) {
    e.preventDefault();
    var q = el('place-q').value.trim();
    if (q.length < 2) { return; }
    initMap();
    results.replaceChildren();
    setStatus(d.tSearching);
    getJson(api + '/search?q=' + encodeURIComponent(q)).then(function (r) {
      setStatus(r.providerError ? d.tProvider : '');
      r.zones.forEach(function (z) {
        results.appendChild(li(z.name, d.tZone + (z.locality ? ' · ' + z.locality : ''), function () {
          results.replaceChildren(); placePin(z.lat, z.lon, z.name);
        }));
      });
      r.places.forEach(function (p) {
        var name = p.name || p.display_name.split(',')[0];
        results.appendChild(li(name, p.display_name, function () {
          results.replaceChildren(); placePin(Number(p.lat), Number(p.lon), name);
        }));
      });
      if (!r.zones.length && !r.places.length && !r.providerError) { setStatus(d.tNoresults); }
    }).catch(function () { setStatus(d.tProvider); });
  });

  el('use-current').addEventListener('click', function () {
    if (!('geolocation' in navigator)) { setStatus(d.tDenied); return; }
    setStatus(d.tLocating);
    navigator.geolocation.getCurrentPosition(function (pos) {
      setStatus('');
      initMap();
      placePin(pos.coords.latitude, pos.coords.longitude, null);
    }, function () { setStatus(d.tDenied); }, { enableHighAccuracy: true, timeout: 10000, maximumAge: 60000 });
  });

  if (lowData) {
    // Low-data mode: no map tiles until the customer asks for them.
    var loadBtn = el('load-map');
    loadBtn.hidden = false;
    el('map').classList.add('map-box-idle');
    loadBtn.addEventListener('click', function () { el('map').classList.remove('map-box-idle'); initMap(); });
    if (hasInitial) { placePin(start[0], start[1], null, true); }
  } else {
    initMap();
  }
})();
