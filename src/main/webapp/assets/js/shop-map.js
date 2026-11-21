/* SheshBazar seller shop map preview: OpenStreetMap + Leaflet. Shows the saved shop location with a draggable
   pin that fills the Latitude / Longitude fields (saved with "Save shop details"). Typing coordinates or using
   GPS moves the pin. Progressive enhancement: without JavaScript or tiles the coordinate fields still work. */
(function () {
  'use strict';
  var section = document.getElementById('shop-map-section');
  if (!section || typeof L === 'undefined') { return; }
  var d = section.dataset;
  var form = section.closest('form');
  var latIn = form.querySelector('[name=lat]');
  var lonIn = form.querySelector('[name=lon]');
  var status = document.getElementById('shop-map-status');
  var box = document.getElementById('shop-map');
  // Same bounds the server accepts (Bangladesh).
  var BOUNDS = { latMin: 20.5, latMax: 26.7, lonMin: 88.0, lonMax: 92.7 };
  var map = null, pin = null;
  var saved = [Number(d.lat), Number(d.lon)];

  function inBounds(lat, lon) {
    return isFinite(lat) && isFinite(lon) && lat >= BOUNDS.latMin && lat <= BOUNDS.latMax
      && lon >= BOUNDS.lonMin && lon <= BOUNDS.lonMax;
  }
  function setStatus(text) { status.textContent = text || ''; }
  function pinIcon() {
    return L.divIcon({ className: 'map-pin', html: '<i class="bi bi-shop"></i>', iconSize: [36, 36], iconAnchor: [18, 34] });
  }
  function current() { return [Number(latIn.value), Number(lonIn.value)]; }

  function init() {
    section.querySelector('.shop-map-fallback').hidden = true;
    box.hidden = false;
    var start = inBounds(current()[0], current()[1]) ? current() : saved;
    map = L.map(box, { scrollWheelZoom: false }).setView(start, 16);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
    }).addTo(map);
    pin = L.marker(start, { draggable: true, icon: pinIcon(), keyboard: true, title: d.tPin }).addTo(map);
    pin.on('dragend', function () {
      var p = pin.getLatLng();
      if (!inBounds(p.lat, p.lng)) {
        pin.setLatLng(current());
        setStatus(d.tOutside);
        return;
      }
      latIn.value = p.lat.toFixed(6);
      lonIn.value = p.lng.toFixed(6);
      setStatus(d.tMoved);
    });
    map.on('click', function (e) { pin.setLatLng(e.latlng); pin.fire('dragend'); });
  }

  // Coordinates typed by hand (or filled by "Use my location") move the pin.
  function syncFromFields() {
    if (!pin) { return; }
    var c = current();
    if (inBounds(c[0], c[1])) {
      pin.setLatLng(c);
      map.panTo(c);
      setStatus('');
    }
  }
  latIn.addEventListener('change', syncFromFields);
  lonIn.addEventListener('change', syncFromFields);

  var reset = document.getElementById('shop-map-reset');
  if (reset) {
    reset.hidden = false;
    reset.addEventListener('click', function () {
      latIn.value = d.lat; lonIn.value = d.lon;
      syncFromFields();
      setStatus(d.tReset);
    });
  }

  if (document.documentElement.classList.contains('low-data')) {
    // Low-data mode: load map tiles only when asked.
    var btn = document.getElementById('shop-map-load');
    btn.hidden = false;
    btn.addEventListener('click', function () { btn.hidden = true; init(); });
  } else {
    init();
  }
})();
