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
    sbTileLayer().addTo(map);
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

  /** Full place search (pickup zones + OpenStreetMap geocoder): only on an explicit Search / Enter. */
  function runSearch(q) {
    if (q.length < 2) { return; }
    closeSuggest();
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
  }

  el('place-search').addEventListener('submit', function (e) {
    e.preventDefault();
    runSearch(input.value.trim());
  });

  /* ---------- Live suggestions while typing (same behaviour as the Home search box) ----------
     Only SheshBazar pickup zones are suggested live (local, instant). The OpenStreetMap geocoder is not
     queried per keystroke: its usage policy forbids autocomplete, so it runs only on an explicit search. */
  var input = el('place-q');
  var sug = el('place-suggest');
  var st = sug.dataset;
  var sugTimer = null, sugController = null, sugItems = [], sugActive = -1;

  function closeSuggest() {
    clearTimeout(sugTimer);
    sug.hidden = true; sug.replaceChildren(); sugItems = []; sugActive = -1;
    input.setAttribute('aria-expanded', 'false'); input.removeAttribute('aria-activedescendant');
  }

  function setSugActive(i) {
    sugItems.forEach(function (item, n) {
      item.setAttribute('aria-selected', n === i ? 'true' : 'false'); item.classList.toggle('active', n === i);
    });
    sugActive = i;
    if (i >= 0) { input.setAttribute('aria-activedescendant', sugItems[i].id); sugItems[i].scrollIntoView({ block: 'nearest' }); }
    else { input.removeAttribute('aria-activedescendant'); }
  }

  function sugOption(icon, title, meta, pick) {
    var item = document.createElement('li');
    item.id = 'place-suggest-' + sugItems.length;
    item.setAttribute('role', 'option');
    item.setAttribute('aria-selected', 'false');
    var i = document.createElement('i');
    i.className = 'bi ' + icon + ' text-brand';
    i.setAttribute('aria-hidden', 'true');
    var text = document.createElement('span');
    text.className = 'suggest-text';
    var strong = document.createElement('strong');
    strong.textContent = title;
    text.appendChild(strong);
    if (meta) { var small = document.createElement('small'); small.textContent = meta; text.appendChild(small); }
    item.appendChild(i); item.appendChild(text);
    item.pick = pick;
    // mousedown fires before the input loses focus, so the click is not lost.
    item.addEventListener('mousedown', function (e) { e.preventDefault(); pick(); });
    sug.appendChild(item); sugItems.push(item);
  }

  function pickZone(z) {
    input.value = z.name;
    closeSuggest();
    results.replaceChildren();
    setStatus('');
    initMap();
    placePin(z.lat, z.lon, z.name);
  }

  function renderSuggest(q, data) {
    sug.replaceChildren(); sugItems = []; sugActive = -1;
    data.zones.forEach(function (z) {
      sugOption(z.type === 'CAMPUS' ? 'bi-mortarboard' : 'bi-geo-alt', z.name,
        st.tZone + (z.locality ? ' · ' + z.locality : ''), function () { pickZone(z); });
    });
    if (!data.zones.length) {
      var none = document.createElement('li');
      none.className = 'suggest-empty';
      none.id = 'place-suggest-none';
      none.textContent = st.tNone;
      sug.appendChild(none);
    }
    if (q.length >= 3) {
      sugOption('bi-search', st.tAll.replace('{0}', q), null, function () { runSearch(q); });
    }
    sug.hidden = false;
    input.setAttribute('aria-expanded', 'true');
  }

  input.addEventListener('input', function () {
    clearTimeout(sugTimer);
    var q = input.value.trim();
    if (q.length < 2) { closeSuggest(); return; }
    // Small debounce: one request after the customer pauses typing, earlier requests are aborted.
    sugTimer = setTimeout(function () {
      if (sugController) { sugController.abort(); }
      sugController = typeof AbortController === 'function' ? new AbortController() : null;
      fetch(api + '/suggest?q=' + encodeURIComponent(q), {
        headers: { Accept: 'application/json' }, credentials: 'same-origin', signal: sugController ? sugController.signal : undefined
      }).then(function (r) { return r.ok ? r.json() : null; })
        .then(function (data) { if (data && input.value.trim() === q) { renderSuggest(q, data); } })
        .catch(function () { /* aborted or offline: the Search button still works */ });
    }, 200);
  });

  input.addEventListener('keydown', function (e) {
    if (sug.hidden) { return; }
    if (e.key === 'ArrowDown') { e.preventDefault(); if (sugItems.length) { setSugActive((sugActive + 1) % sugItems.length); } }
    else if (e.key === 'ArrowUp') { e.preventDefault(); if (sugItems.length) { setSugActive(sugActive <= 0 ? sugItems.length - 1 : sugActive - 1); } }
    else if (e.key === 'Enter' && sugActive >= 0) { e.preventDefault(); sugItems[sugActive].pick(); }
    // First Escape only closes the list (the browser would otherwise also clear the search text).
    else if (e.key === 'Escape') { e.preventDefault(); closeSuggest(); }
  });
  input.addEventListener('blur', function () { setTimeout(closeSuggest, 150); });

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
