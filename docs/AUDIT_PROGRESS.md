# Final pre-deployment audit: progress checklist

Resume point for interrupted sessions. Rules: test only on `sheshbazar_qa` + scratch Tomcat :8081;
never deploy/restart :8080; never write to the live `sheshbazar` database; keep QA DB and backups.

Baseline when the audit started: commit `b9a1f82`, clean tree, :8080 PID 15080, :8081 running on `sheshbazar_qa`.

## 1. Map (My Shop + location page)
- [x] Root cause: site-wide `Referrer-Policy: same-origin` stripped the Referer from tile requests; the My Shop
      map (shop-map.js) did not override it per tile, so OSM served its "403 Access blocked" image (HTTP 200).
- [x] Fix: shared `map-tiles.js` (always sends origin as Referer + attribution), provider configurable
      (`MAP_TILE_URL` ...), CSP follows the config. CARTO was tried first: now returns "API KEY REQUIRED"
      watermark tiles for every request -> rejected. Default = OSM standard tiles (policy-compliant light use).
- [x] Verified (map_check.mjs, 25/25): real tiles (byte-compared), Referer, attribution, click/drag pin, GPS,
      reset, low-data on request, location page guest/customer, 360px.

## 2. Website-wide testing (QA only)
- [x] Guest / customer / seller / admin flows: site_e2e.sh 125/125 (incl. RBAC matrix, CSRF, validation, notifications, log scan)
- [x] Browser crawl all roles, 99 pages x 2 widths: site_browser.mjs 611/611 (JS/CSP, overflow, images, pw toggles, autocomplete)
- [x] Re-run earlier suites: product 100/100 + 39/39; My Shop 109/112 + 27/28 (all explained: duplicate-mobile data + intentional 422)
- [x] Unit tests 126/126 (QA DB)

## 3. Live database audit (read only)
- [x] Probe product/batch fully removed (0 rows, no orphans; AUTO_INCREMENT +1 only)
- [x] Expired batches (now 4: 12,27,35,40) / listings 26,30,35 / 10 notifications / 6 alert rows = expiry scanner, times match
- [x] Live vs pre-testing dump (sb_audit_snapshot, read-only diff): no unexpected change

## 4. Bugs found / fixed
- Map tiles blocked (missing Referer) -> fixed, commit 2398a56 (+ config test)
- Test-quality gap: earlier map test accepted placeholder tiles -> now byte-compares tiles

## 5. Final report
- [x] Written

## 6. All Deals review (follow-up)
- [x] "Audit Box" x3 = test data from site_e2e.sh (verified: created by test runs, no references) -> removed from QA only
- [x] Other test leftovers removed from QA: 3 test products, 3 test shop images; curated Muri photo restored
- [x] Rescue box gift placeholder removed (card + details page)
- [x] 5 weak photos replaced (001, 003, 024, 031, 038); milk kept after review
- [x] Shop-name wrap fix on cards
- [x] deals_check.mjs 43/43 (with temporary photo-less product + box, removed afterwards); site_browser 605/605; product suites 100/100 + 39/39
- [x] Test scripts clean up after themselves

## 7. Customer experience improvements
- [x] Price consistency investigated (two different Kalojam listings), order review / order details price breakdown
- [x] Location live autocomplete (local pickup zones, debounce, keyboard, mouse, no-match message)
- [x] "Reserve" → "Order" (EN + BN), internal hold unchanged
- [x] Cancel order (rule, confirmation, stock restored once, notifications, seller/admin views)
- [x] Account dashboard labels (EN + BN)
- [x] Tests: 133 unit, 109 customer-experience browser checks, 43 All Deals, 605 crawl, 100 + 39 product photos
- [x] 8080 and the live database untouched

## 8. Pickup window validation
- [x] Both dates shown for windows crossing midnight (Dhaka time) on every pickup display
- [x] Orders refused after the pickup window ends: add-to-cart, checkout and payment (old pages included)
- [x] Clear EN + BN error messages
- [x] Tests: 138 unit, 31 pickup-window QA checks, 109 customer-experience checks, all-roles crawl
- [x] Existing orders, stock and pickup codes unchanged; 8080 and the live database untouched

## 9. XSS fix and UI/UX polish (after the final audit)
- [x] Message arguments and names HTML-escaped (notifications, flash, login errors, greetings, shop logo alt)
- [x] CSP limited to the exact CDN files and folders in use
- [x] Regular price / savings rows only with a saving; seller order table layout; saved-location placeholder; home search on phones; "Order holds"
- [x] Tests: 142 unit, XSS 15/15, customer experience 109/109, pickup window 31/31, role access 123/123
- [x] QA only (8081 redeployed with approval); 8080 and the live database untouched; no migrations run

## 10. Blocker B3: published demo passwords
- [x] All 16 live account passwords rotated (password_hash only; IDs, roles, relationships unchanged)
- [x] Verified before and after: new passwords work, published passwords no longer work on live
- [x] Rollback copy of the old hashes kept outside the repository
- [x] README and V3 comment no longer publish passwords; local credentials git-ignored
- [x] No reset or reseed, no V5, no deploy or restart; nothing pushed
