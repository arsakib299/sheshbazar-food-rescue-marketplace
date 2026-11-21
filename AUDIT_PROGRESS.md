# Final pre-deployment audit: progress checklist

Resume point for interrupted sessions. Rules: test only on `sheshbazar_qa` + scratch Tomcat :8081;
never deploy/restart :8080; never write to the live `sheshbazar` database; keep QA DB and backups.

Baseline when the audit started: commit `c3118b7`, clean tree, :8080 PID 15080, :8081 running on `sheshbazar_qa`.

## 1. Map (My Shop + location page)
- [x] Root cause: site-wide `Referrer-Policy: same-origin` stripped the Referer from tile requests; the My Shop
      map (shop-map.js) did not override it per tile, so OSM served its "403 Access blocked" image (HTTP 200).
- [x] Fix: shared `map-tiles.js` (always sends origin as Referer + attribution), provider configurable
      (`MAP_TILE_URL` ...), CSP follows the config. CARTO was tried first: now returns "API KEY REQUIRED"
      watermark tiles for every request -> rejected. Default = OSM standard tiles (policy-compliant light use).
- [x] Verified (map_check.mjs, 25/25): real tiles (byte-compared), Referer, attribution, click/drag pin, GPS,
      reset, low-data on request, location page guest/customer, 360px.

## 2. Website-wide testing (QA only)
- [ ] Guest: home, search, autocomplete, deal details, registration
- [ ] Customer: login, browse, filters, cart, reservation, payment, pickup code, orders, account
- [ ] Seller: dashboard, products, optional image, listings, discounts, batches, pickups, My Shop
- [ ] Admin: dashboard, sellers, customers, moderation, orders, reports, audit log, clock
- [ ] Show/hide password everywhere; product images + missing-image behaviour
- [ ] Links/buttons crawl; validation messages; notifications; mobile 360px; RBAC/security; JS + server errors

## 3. Live database audit (read only)
- [ ] Probe product/batch fully removed
- [ ] Explain the 3 expired batches / 3 listings / notifications
- [ ] Compare live vs pre-testing backup; list every unexpected change

## 4. Bugs found / fixed
(none yet)

## 5. Final report
- [ ] Written
