/* SheshBazar deals map: one pin per shop with live deals (from the hidden #deal-pins list), Leaflet + the configured
   tile provider (map-tiles.js). Popups are built with DOM text nodes, never HTML strings, so shop names cannot inject
   markup. Progressive enhancement: without JavaScript or Leaflet the same shops stay visible as a plain list. */
(function () {
  'use strict';
  var box = document.getElementById('deals-map');
  var list = document.getElementById('deal-pins');
  if (!box || !list || typeof L === 'undefined') { return; }
  var t = box.dataset;
  var pins = Array.prototype.map.call(list.querySelectorAll('li[data-lat]'), function (li) {
    return { lat: Number(li.dataset.lat), lon: Number(li.dataset.lon), name: li.dataset.name,
             count: li.dataset.count, price: li.dataset.price, href: li.dataset.href };
  }).filter(function (p) { return isFinite(p.lat) && isFinite(p.lon); });
  if (!pins.length) { return; }

  box.hidden = false;
  list.hidden = true;
  var map = L.map(box, { scrollWheelZoom: false });
  sbTileLayer().addTo(map);

  function icon(count) {
    return L.divIcon({ className: 'map-pin deal-pin', html: '<span>' + Number(count) + '</span>', iconSize: [36, 36], iconAnchor: [18, 34] });
  }
  function popup(p) {
    var wrap = document.createElement('div');
    var name = document.createElement('strong');
    name.textContent = p.name;
    var info = document.createElement('div');
    info.className = 'small';
    info.textContent = p.count + ' ' + t.tDeals + ' · ' + t.tFrom + ' ' + p.price;
    var link = document.createElement('a');
    link.href = p.href;
    link.textContent = t.tOpen;
    wrap.appendChild(name);
    wrap.appendChild(info);
    wrap.appendChild(link);
    return wrap;
  }

  var bounds = [];
  pins.forEach(function (p) {
    L.marker([p.lat, p.lon], { icon: icon(p.count), title: p.name, keyboard: true }).addTo(map).bindPopup(popup(p));
    bounds.push([p.lat, p.lon]);
  });
  if (t.originLat && t.originLon) {
    var me = [Number(t.originLat), Number(t.originLon)];
    L.circleMarker(me, { radius: 7, color: '#1b6f41', fillColor: '#1b6f41', fillOpacity: 0.9 }).addTo(map);
    bounds.push(me);
  }
  if (bounds.length === 1) { map.setView(bounds[0], 15); } else { map.fitBounds(bounds, { padding: [30, 30], maxZoom: 16 }); }
})();
