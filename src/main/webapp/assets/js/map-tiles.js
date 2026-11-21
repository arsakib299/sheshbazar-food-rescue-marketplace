/* Shared Leaflet tile layer for every SheshBazar map. The provider comes from server configuration
   (MAP_TILE_URL, MAP_TILE_SUBDOMAINS, MAP_TILE_ATTRIBUTION, MAP_TILE_MAX_ZOOM; default OpenStreetMap).
   Tile requests always send the page origin as Referer: the site-wide Referrer-Policy is "same-origin",
   which would otherwise strip it, and OpenStreetMap answers tile requests without a Referer with a
   "403 Access blocked" image (its tile usage policy requires one). */
(function () {
  'use strict';
  window.sbTileLayer = function () {
    var cfg = (document.getElementById('sb-map-tiles') || {}).dataset || {};
    return L.tileLayer(cfg.url || 'https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      subdomains: cfg.subdomains || 'abc',
      maxZoom: Number(cfg.maxZoom) || 19,
      referrerPolicy: 'strict-origin-when-cross-origin',
      attribution: cfg.attribution
        || '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
    });
  };
})();
