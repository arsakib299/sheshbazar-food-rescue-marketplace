# SheshBazar Build Log

## Plan

| Phase | Scope |
|-------|-------|
| 0 | Maven WAR project, package layout, `schema.sql`, HikariCP pool, config from env / `db.properties`, design-system CSS + layout tag files, i18n bundles, injectable `DemoClock`, login / registration / sessions, role + CSRF filters, role dashboards, abstract `User` and `Listing` |
| 1 | Seller registration + OTP (dev), admin verification (State pattern + `audit_log`), shop profile, products & batches, expiry status, live countdown, background scanner, auto-hide of expired batches, seller alert thresholds with unique alerts |
| 2 | Discount engine (Strategy + price floor), accept / modify / reject / custom discount, earnings preview, "Today's actions" |
| 3 | Marketplace (home, search, filters, sort), zones + radius search, product page, cart, 15-min reservation hold + release, checkout re-validation, pickup code, Cash on Pickup, simulated online payment, order history, atomic stock decrement |
| 4 | Food-safety policies, Rescue Box, pickup windows, reports with auto-pause, no-show policy, admin metrics, savings tracker, pickup confirmation by code, relist templates |
| 5 | Demo clock UI, in-app notifications, seed data, Bangla + English, low-data mode, empty/loading/error states, responsive + accessibility + heuristics pass |
| 6 | Docker packaging, JUnit tests, bug fixing |
| 7 | README, docs, cleanup, final verification |

## Environment

- JDK 26 installed locally; code compiles with `--release 17` so it runs on Java 17+ (Docker image uses Java 21).
- Maven 3.10, MySQL 8.0.46 (local service), Tomcat 10.1.62 (downloaded to a scratch folder for local runs only).
- Docker is **not installed** on the build machine, so the Docker files are written to spec but could not be executed here.
- A dedicated MySQL user `sheshbazar` (privileges limited to the `sheshbazar` schema) was created; its password lives only in the git-ignored `src/main/resources/db.properties`.

## Decisions

- **Composition root instead of a DI framework**: `AppContext` wires repositories and services once at startup (`AppContextListener`).
- **Transactions**: `TransactionManager` binds one JDBC connection to the thread; repositories (`JdbcSupport`) join it automatically.
- **Time**: every time-sensitive class receives a `java.time.Clock`; production uses `DemoClock` (real UTC + admin offset, persisted in `settings`). Stored as UTC `DATETIME(3)`, shown in Asia/Dhaka.
- **Passwords**: PBKDF2-HMAC-SHA256, 210k iterations, random salt (JDK only, no extra library).
- **i18n**: `messages_en.properties` and `messages_bn.properties` are both complete; a key-parity check keeps them in sync. Notifications are stored as key + arguments so they render in the reader's language.
- **Layout**: JSP tag files (`page`, `navbar`, `field`, `dealCard`, ...) replace include fragments; scriptlets are disabled in `web.xml`.
- **CSP**: strict Content-Security-Policy (no inline scripts); translated JS labels are passed through `data-*` attributes.
- **Sold-out** is derived (`quantity == 0`) rather than a stored status; `HIDDEN` was dropped from the listing states.
- **Reservations table**: not created. A reservation is an order in status `HELD` with `hold_expires_at`; its `order_items` say which stock to release. One concept, one table.
- **Rescue Box pricing**: stored in the same listing columns: `original_price` = declared minimum value, `floor_price` = fixed box price, so savings use the same formula.
- **Reviews table**: not created (no review feature in scope).
- `slf4j-jdk14` is added only to route HikariCP's SLF4J logging into Tomcat's java.util.logging.

## Progress

### Phase 0 - done
Maven WAR, schema, HikariCP, config (env > db.properties), design-system CSS, layout tag files, en/bn bundles, DemoClock, PBKDF2 login (5 failures lock 15 min), customer + seller registration, mobile OTP (dev fallback), session fixation protection, CSRF filter, role filter, separate `/admin-login`, security headers, error pages, abstract `User`/`Listing` hierarchies, value objects, State enums. Smoke-tested on Tomcat 10.1 with curl; 17 unit tests pass.

### Phase 1 - done
Admin seller verification (approve / reject / request info / suspend / reinstate) enforced by the `SellerStatus` state machine, every decision in `audit_log` and notified to the seller; approval requires a verified mobile. Seller shop profile, re-submission, alert-threshold preferences. Products and batches with expiry state badges and live countdowns. Publishing a batch applies the food-safety cap + stop-selling buffer (`sell_until`). `BackgroundJobs` (single `ScheduledExecutorService`) runs `ExpiryScanService`: expired batches -> `EXPIRED`, Observer subscribers hide the listing and notify the seller; threshold alerts are inserted with `INSERT IGNORE` on `UNIQUE(batch_id, threshold_hours)`. Only the tightest crossed threshold is announced so a late batch does not trigger four alerts at once. 39 unit tests pass; flows smoke-tested on Tomcat.

### Phase 2 - done
`DiscountEngine` (time ladder 72h/48h/24h/12h/6h -> 10-50 %, +10 points stock pressure when more than 70 % of the batch is unsold, capped at 60 %; quotes always clamped to the seller's floor). `DiscountService` records every seller decision (ACCEPTED / MODIFIED / CUSTOM / REJECTED / REMOVED) in `discount_rules`; a price only changes when the seller saves. A rejected suggestion level is not shown again until the ladder reaches a deeper step. Seller listing page with live earnings-per-unit preview (JS mirrors the server rule; the server recomputes on save), pickup-window editing, pause / resume / remove. Dashboard "Today's actions": discount now (one-click accept), holds about to expire, batches expiring within 24 h, pickup-code entry. 61 unit tests pass.

### Phase 3 - done
Customer marketplace: home (location selector, search, promo, category chips, nearby, expiring soon, flash deals >= 40 %, rescue boxes, popular stores), search with category / type / radius (1, 3, 5, 10 km: SQL bounding box on `idx_shops_coords`, then Haversine in Java) and sorting by nearest, highest discount or expiring soonest. Location by zone, browser GPS (nearest zone label) or saved place. Product page with live countdown, pickup window, shop address, cancellation rule and savings. Session cart (ids + quantities only; prices recomputed on the server). Checkout re-validates every line through `SellabilityChecker` (availability, stop-selling buffer, food-safety policy), takes stock with atomic conditional UPDATEs (`StockReserver`) and creates one HELD order per shop with a 15-minute hold and a unique 6-digit pickup code. Payment re-checks hold time and expiry, then Cash on Pickup or Simulated Online via `PaymentMethodFactory`. Holds are released by the scheduler; order status changes use optimistic `WHERE status = ?` updates so payment and release cannot both win. Customer order history, order page with pickup code, account page with savings tracker and saved places.
- Tests: 73 (adds two-buyers-last-unit concurrency, many-buyers no-oversell, Haversine / bounding box, and a JDBC test of the real UPDATE + unique alert key that is skipped when no DB is reachable).
- Surefire runs with `-Xmx256m` because the build machine is memory constrained.

### Phase 4 - done
Food-safety policies wired into publishing, relisting, rescue boxes and checkout. Rescue Box creation (fixed price, declared minimum value > price, count, pickup window, sold until the safety cap / shortly before pickup ends; atomic `box_remaining` decrement). Relist from template via the `SingleItemListing` copy constructor (new batch + listing in one transaction; discount intentionally not copied, so the seller decides again). Customer reports (one per customer per listing, unique key) with auto-pause at the configurable threshold (3) and an admin moderation queue (resume / pause / dismiss / remove, audited, seller notified). Seller pickups page: confirm by 6-digit code (constant-time compare; Cash on Pickup marked paid), mark no-show after the window ends (stock returns, `NoShowPolicy` revokes Cash on Pickup at 3). Admin dashboard metrics, customer management (reset no-shows, enable / disable), order monitoring, audit log. 78 unit tests pass; all flows smoke-tested.

### Phase 5 - done
Admin demo clock (+1 h / +6 h / +24 h / back to real time; offset persisted in `settings`; background jobs run immediately after each jump; changes audited) and stop-selling buffer setting that recomputes `sell_until` for open listings. In-app notification centre for all roles (messages stored as i18n key + args). Seed data (`db/seed.sql`, generated with relative times so it is always fresh). English and Bangla bundles complete and in sync. Low-data mode cookie hides imagery. Empty states, skeleton loading on filtered search, friendly error pages, inline validation everywhere. Responsive and accessibility pass at 360 px using a headless-Chrome device-emulation script: every customer, seller and admin page measured with no horizontal overflow and no console errors (see `docs/UX_REVIEW.md` for the Nielsen heuristics review and the three bugs it found).

### Phase 6 - done
- `Dockerfile` (multi-stage: Maven + Temurin 21 builds and tests the WAR; Tomcat 10.1 on JRE 21 runs it as ROOT, curl health check), `docker-compose.yml` (MySQL 8 with a named volume, utf8mb4, UTC, health check; schema + seed loaded on first start; app waits for a healthy DB; all credentials from `.env`), `.env.example`, `.dockerignore` (keeps the local `db.properties` out of the image).
- **Not executed**: Docker is not installed on the build machine. Verified instead: compose YAML structure parses; the init order (schema then seed) is the same one used locally; the environment-variable configuration path was proven by starting Tomcat with a wrong `DB_USER` env var (MySQL rejected exactly that user) and then with normal config.
- Tests: 94 unit tests (adds bundle key parity / MessageFormat validity, form validation, order totals and pickup codes, URL role rules, open-redirect protection).
- End-to-end script (seller registers -> OTP -> admin approves -> publish -> accept 60 % suggestion -> floor clamps to ৳80 -> customer reserves -> pays -> seller confirms code -> savings +৳140 -> demo clock +6 h releases a hold and expires the batch -> security spot checks): 28/28 checks pass.

### Phase 7 - done
README.md (description, features, stack, architecture diagram, OOP concept map, patterns, database overview, local and Docker setup, seed accounts, demo-clock guide, tests, security, screenshot placeholder, limitations, future scope). Removed unused methods found in a final scan. Final verification: `mvn clean package` builds, 94 unit tests pass, the WAR deploys on Tomcat 10.1.62, the end-to-end script passes 28/28.

## Known limitations
- Docker files not executed on the build machine (Docker not installed).
- OTP and online payment are simulated; one photo per product; one pickup window per listing; straight-line distances.

## Improvement round: navigation, location and search (after Phase 7)
- Navigation: admin navbar collapses below 1200 px (no overflow 992-1400 px); role-based Reserve vs "View deal" (server still rejects cart/checkout for sellers and admins); logged-in users are redirected away from login/register pages with "You are already logged in"; seller login mode survives a failed attempt; admin logout goes to /admin-login; breadcrumbs on Rescue Box, Relist, Checkout, Shop pages and a Back link on Location; `aria-current` on active navigation items and the bell; guest bottom bar shows "Log in".
- Location: Daffodil International University zone (coordinates from OpenStreetMap way 587828519 via Nominatim: 23.879092, 90.321482), `zones.locality` and `zones.popular` columns with migration `db/migrations/V2__zone_locality_popular_diu.sql` (applied to the local DB without touching other data), popular-place chips, search by acronym ("DIU").
- Interactive map (Leaflet 1.9.4 + OpenStreetMap tiles, SRI-pinned): place search, click/drag pin, current location, reverse-geocoded address, nearby zones and shops with live deal counts; geocoding proxied by `GeoService` (/api/geo/search|reverse|nearby) with 1 req/s throttle, cache and identifying User-Agent; CSP widened only for `img-src https://tile.openstreetmap.org`. Low-data mode loads the map only on request.
- Verified: 98 unit tests, link crawl for all roles, 360-1400 px layout checks, a scripted browser run of search -> pick -> map click -> save.

## DIU demo shops
- `db/migrations/V3__diu_demo_shops.sql` (generated, idempotent, additive): 4 verified demo sellers/shops named "... (Demo)" with demo.* e-mails in the DIU zone, placed on real OpenStreetMap points near Daffodil Smart City (looked up via Nominatim): Paragram - Khagan Bazar road (0.45 km), Sapphire Resort Road (0.5 km), Khagan Bazar (1.1 km), Akran Bazar (2.6 km). 15 products, batches numbered by run date, listings with sell-until computed like the app (food-safety cap + the current stop-selling buffer read from `settings`), mixed seller-chosen discounts with matching `discount_rules`, an audited approval per demo seller.
- Applied to the local DB: 16 users, 10 shops, 43 products, 43 listings; a second run added nothing; a fingerprint of existing shops, their listings/stock and all orders was identical before and after. The first attempt stopped on a collation mismatch (fixed with `SET NAMES ... utf8mb4_unicode_ci`); because every statement is idempotent the re-run simply completed it.
- Verified in the running app: DIU location -> 4 demo shops in Nearby deals; radius 1 km = 8 deals, 3/5/10 km = 15; nearest-first distances 446 m to 2.6 km; floor price clamps Beef Tehari to 44 %; map nearby panel lists all four; Dhanmondi shows none of them.
- Docker: the file is mounted as `03-diu-demo-shops.sql` so a fresh container includes the demo shops.

## Final QA audit
Run against an isolated copy of the live database (`sheshbazar_qa`, refreshed from a dump before each suite) served by a scratch Tomcat on port 8081; the live database and the permanent Tomcat were not touched. The QA database was dropped afterwards.
- Results on the final build: 98 unit tests (JDBC test pointed at the QA copy), 134 QA journey checks, 28 end-to-end checks, browser map/geolocation/low-data checks, link crawl in English and Bangla for all roles (no broken links), 93 page x width checks (360/768/1280 px) plus 320/390 px spot checks.
- Bugs found and fixed: (1) location page returned HTTP 500 whenever a location was already set (`LocationContext.getPoint()` had been removed as unused but the map page needs it); (2) location button overflowed narrow phones for long place names such as DIU; (3) an unreadable GPS position showed the generic "fix the highlighted fields" message; (4) a crafted "approve" on a suspended seller was accepted and audited as "Approved" instead of requiring "Reinstate"; (5) migration V3 computed listing times from the run clock instead of the stored batch expiry, so an interrupted first run left one live listing whose pickup ends 16 s after its batch expiry (migration fixed; the live row self-resolves at 12:30 UTC today).
- Not present (not a bug, outside "no new features"): live search autocomplete on Home / All Deals; search is submit-based.

## Live search autocomplete and bug #5
- Autocomplete on Home and All Deals: `GET /api/suggest?q=` (`MarketplaceService.suggest`, same availability rules as search, nearest first when a location is set) returns up to 6 deals and 3 shops; `app.js` shows them while typing (200 ms debounce, stale requests aborted), ARIA combobox/listbox, arrow keys + Enter / click to open a deal or shop, Escape closes without clearing the text, Enter with no selection still runs the normal search. Texts in English and Bangla.
- Bug #5 fixed in the live database with one guarded UPDATE on listing 29 (pickup_end = batch expiry, sell_until = expiry - 30 min); no orders referenced it; no listing violates the pickup rule now.
- Focused tests: suggestion API cases (product/shop match, DIU distances, 1-char and garbage input, HTML input) and 15 browser checks (360 px and desktop, keyboard, mouse, Escape, empty state, Bangla, no JS errors).

## Seller My Shop improvements
- Database: `db/migrations/V4__shop_profile.sql` (additive, idempotent) adds `shops.opens_at` / `closes_at` (nullable `TIME`) and table `shop_images` (one LOGO and one COVER per shop, `MEDIUMBLOB`, 2 MB check, cascade delete); also in `db/schema.sql`, and `db/seed.sql` truncates `shop_images`. Applied to the local database after a dump backup: row counts of users, shops, sellers, products, batches, listings, orders and notifications identical before and after; the running 8080 build kept working.
- Logo and cover photo: multipart upload on `/seller/shop` (`@MultipartConfig`), `ImageProcessor` detects JPEG/PNG by magic bytes, rejects files over 2 MB, under 64 px or over 8000 px / 40 MP (checked from the header before decoding), centre-crops logos to a square (max 512 px), fits covers in 1600 x 600, re-encodes (removes EXIF/GPS). Served by `MediaServlet` (`/media/shop?id=&kind=`) with ETag, `nosniff` and cache-busting `v=`; images of unverified shops only for the owner and admins. Browser preview via FileReader (data: URL, allowed by the CSP) with client-side type/size checks. Shown on My Shop and the public shop page.
- Opening hours: both or neither, must differ, closing earlier than opening means overnight; `Shop.isOpenAt` uses Bangladesh time and the demo clock; "Open now" / "Closed now" badges on My Shop and the public shop page.
- Map preview: `shop-map.js` (Leaflet, loaded via the new `mapScript` attribute of `t:page`) shows the saved location with a draggable pin; dragging or tapping fills Latitude/Longitude, typed coordinates and "Use my location" move the pin, "Back to saved location", points outside Bangladesh are refused, low-data mode loads it on request, OpenStreetMap link as fallback.
- Account: `AccountService.updateProfile` (name, normalised BD mobile, uniqueness; a changed number becomes unverified and the seller is sent to the OTP page; session name refreshed) and `changePassword` (current password required, wrong attempts count toward the 5-try lock, min 8 chars, confirmation, must differ; PBKDF2; session id and CSRF token rotated; "password changed" notification).
- Notifications: `NotificationFilter` tabs (All, Unread, Expiry alerts, Orders, Account; per role), per-message "Mark as read" (owner-only `UPDATE ... WHERE id = ? AND user_id = ?`), "View" marks read and follows the stored internal link (`safeNext`), New/Read badges; My Shop shows the latest five with the unread count.
- Tests: 115 unit tests (new: `ShopHoursTest`, `ImageProcessorTest`, `AccountServiceTest`), 112 HTTP checks and 28 browser checks on a scratch Tomcat (8081) against an isolated copy of the database (dropped afterwards), link crawl for all roles. Bug found during testing and fixed: images were served as `image/jpeg;charset=UTF-8` because of the site-wide encoding filter.

## Product photos and show/hide password
- Database: `db/migrations/V5__product_images.sql` (additive, idempotent) adds table `product_images` (one photo per product, `MEDIUMBLOB`, 2 MB check, cascade delete, optional `source_url` / `credit` / `license` / `license_url` for attribution); also in `db/schema.sql`, and `db/seed.sql` truncates it. Developed and tested only on an isolated copy of the database (`sheshbazar_qa`); not applied to the live database.
- Upload: optional photo on "Add product" (validated before anything is saved; product and photo in one transaction; a rejected photo keeps the typed form and creates nothing) and upload / replace / remove on the product page. Same pipeline as shop photos: `ImageProcessor` (now taking an `ImageTarget`; products fit 1200 x 900) checks the type by magic bytes, size, pixel limits, re-encodes and drops metadata. Owner-only (`CatalogService` checks the product belongs to the seller's shop). Served by `MediaServlet` at `/media/product?id=` with the same rule as shop photos (verified shops public, otherwise owner/admin only), ETag and `nosniff`. The upload helper moved to `BaseServlet.uploadedPhoto` and is shared with My Shop.
- Display: deal cards (Home, Expiring soon, Flash deals, All deals, shop page), deal details (with licence credit for imported photos), cart, checkout, reservation list and detail, seller products, listings, listing detail and reservations (`t:thumb` tag). Product photo version is read with the listing / product / order-item queries (no blob loaded). A product without a photo has no picture area and no placeholder; rescue boxes keep their gift tile; low-data mode never loads product photos.
- Demo photos: one Wikimedia Commons photo per existing product (43, none repeated, the same item in two shops gets two different photos), licence checked through the Commons API (public domain, CC0, CC BY, CC BY-SA only), stored in `db/product-images/` with `manifest.tsv` and `CREDITS.md`. `com.sheshbazar.tools.ImportProductImages` assigns them only where the product id still has the expected name and no photo, never overwriting a seller's photo or changing anything else.
- Show/hide password: `t:field` renders an eye button for every password input (login, admin login, both registrations, change password); hidden by default, `aria-pressed` state with a fixed accessible name, keyboard operable, turned back into a password field on submit.
- Tests: 123 unit tests (new `ProductImageTest`), 100 new (plus the 140 existing My Shop and general-flow checks, all re-run) HTTP checks and 39 new (plus the 28 existing My Shop checks re-run) browser checks on the scratch Tomcat (8081) against `sheshbazar_qa`.
