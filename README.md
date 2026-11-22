# SheshBazar

**Save More. Waste Less. Share Better.**

*SheshBazar: A Batch-Aware Food Rescue and Discount Marketplace for Bangladesh, Built with Object-Oriented Java.*

SheshBazar ("shesh" means "last" in Bangla) helps shops in Bangladesh sell food that is close to its expiry date instead of throwing it away. Sellers list individual batches with real expiry times, the system suggests a discount as time runs out, and the seller decides. Customers nearby order the food, pay in cash at pickup or with a simulated online payment, and collect it with a 6-digit code.

This is a solo university Java OOP course project.

---

## Features

**Customers** (guests can browse; login is needed to order)
- Home page: location selector, search, category chips, nearby deals, expiring soon, flash deals (40 % off or more), Rescue Boxes and popular stores.
- Search with filters (category, single item or Rescue Box, distance 1 / 3 / 5 / 10 km) and sorting (nearest, highest discount, expiring soonest).
- Location by zone (campus gate, market, neighbourhood), one-click popular places (including Daffodil International University, Daffodil Smart City, Birulia, Savar), saved places (Home, University, Office), or an **interactive OpenStreetMap map**: search real places and addresses, click or drag a pin, use the browser's current location, see the address of the pin and the nearest pickup zones and shops with live deals.
- Product page with live countdown, regular and discounted price, pickup window, shop address and cancellation rule.
- Cart, then "Review your order" and a 15-minute hold on the stock ("Continue to order"). Payment by Cash on Pickup or simulated online payment. 6-digit pickup code. Customer-facing text says "Order"; internally an unpaid order is still a `HELD` order.
- Free cancellation: "Cancel order" (with a confirmation) on unpaid orders and on confirmed orders until the pickup window starts; the stock goes back exactly once, online payments are marked refunded, the seller and the customer are notified. After the window has started the order page says why it can no longer be cancelled.
- Order history, "Your Impact" tracker (Total Money Saved, Items Saved, Completed Orders; completed orders only), reports about wrong expiry or unsafe food.

**Sellers**
- Registration (no NID) with mobile OTP (shown on screen in development mode). Publishing unlocks after admin verification.
- Products with many batches, each with its own quantity and expiry. Expired batches disappear automatically.
- Expiry alerts at 3 days, 1 day, 12 h and 6 h (seller chooses which), sent once per batch and threshold.
- Hybrid discounts: the system suggests, the seller accepts, modifies, rejects or sets a custom percentage or fixed amount. The minimum price is never crossed. Live earnings-per-unit preview.
- "Today's actions": what to discount now, what expires within 24 h, which reservations are about to expire, and a pickup-code box.
- Rescue Boxes (fixed-price surprise bundle with a declared minimum value), relist from a template, pickup confirmation by code, no-show marking.
- **My Shop** profile: shop logo and cover photo (JPG/PNG up to 2 MB, previewed before upload, checked by content, resized and re-encoded on the server), opening and closing hours (overnight hours supported; customers see "Open now" / "Closed now"), an interactive map preview of the saved shop location with a draggable pin, editing name and mobile number (a new number must be verified again by OTP), password change with current-password check, and the latest notifications.
- **Product photos**: an optional photo when a seller adds a product, and upload / replace / remove on the product page (JPG/PNG up to 2 MB, previewed before upload, checked by content, resized and re-encoded on the server). Photos appear on deal cards (Home, Expiring soon, Flash deals, All deals, shop pages), the deal details page, the cart, checkout and reservations, and on the seller's products, listings and reservations. A product without a photo, and every rescue box, is shown without a picture area: there are no placeholder icons or automatic images. Low-data mode never downloads product photos. The demo products carry freely licensed photos from Wikimedia Commons, credited on the deal details page and in `db/product-images/CREDITS.md`.
- Show / hide password (eye button) on every password field: login, admin login, both registration forms and the change-password form.
- Notification centre with read/unread status, filters (All, Unread, Expiry alerts, Orders, Account) and "mark as read" per message or for all.

**Admins** (separate login URL)
- Seller verification queue: approve, reject, request more information, suspend, reinstate. Every decision goes to the audit log.
- Listing moderation: three customer reports auto-pause a listing and put it in the queue.
- Customer management: no-show counts and Cash on Pickup reset (lost after 3 no-shows), enable or disable accounts.
- Order monitoring, platform metrics, audit log.
- **Demo clock**: fast-forward application time to show expiry, alerts and hold release live.

**Everywhere**: English and Bangla (full Bangla for navigation and the customer flow), mobile-first layout tested at 360 px, low-data mode, accessible markup, friendly empty and error states.

---

## Tech stack

| Layer | Technology |
|-------|------------|
| Language | Java 17 (compiled with `--release 17`; runs on 17, 21 and later) |
| Web | Jakarta Servlet 6, JSP 3.1, JSTL 3 (no scriptlets) |
| Server | Apache Tomcat 10.1 |
| Data | MySQL 8, JDBC with prepared statements, HikariCP pool |
| Front end | HTML5, CSS3 (one design-system file), vanilla JavaScript, Bootstrap 5.3, Bootstrap Icons, Google Fonts (Inter, Hind Siliguri) |
| Build and tests | Maven, JUnit 5 |
| Packaging | Docker, Docker Compose |

No Spring, no JPA/Hibernate, no front-end framework.

---

## Architecture

MVC + Service + Repository, wired by hand in one composition root (`config.AppContext`).

```
 Browser (JSP views, app.js)
        |
        v
 Filters ............ SecurityHeaders -> CSRF -> ViewContext (language, low-data, demo time) -> Auth (roles)
        |
        v
 Controllers ........ controller.*            servlets: read the request, call one service, forward to a JSP
        |
        v
 Services ........... service.*               business rules and transactions
   |    |    |            strategy.*          discount strategies + DiscountEngine
   |    |    |            policy.*            food-safety, no-show and report policies
   |    |    +---------- service.payment.*   PaymentMethod implementations
   |    +--------------- service.event.*     expiry Observer (publisher + listeners)
   |                     service.notification.* Notifier -> InAppNotifier
   v
 Repositories ....... repository.*            interfaces (Repository<T>, ...)
        |             repository.jdbc.*       JDBC implementations on JdbcSupport
        v
 MySQL 8

 Background ......... scheduler.BackgroundJobs  one ScheduledExecutorService: expiry scan + hold release
 Time ............... util.DemoClock            injectable java.time.Clock used by all time-sensitive code
 Model .............. model.*                   domain classes, value objects, status state machines
```

Packages: `controller`, `service`, `repository`, `model`, `strategy`, `policy`, `util`, `exception`, `scheduler`, `filter`, `config`.

---

## OOP concept map

| Concept | Where |
|---------|-------|
| Abstraction / abstract classes | `User` (abstract `getRole()`, `getHomePath()`), `Listing` (abstract `getPayablePrice()`, `isAvailableAt(Instant)`, `getStock()`), `JdbcSupport`, `BaseServlet` |
| Inheritance | `Customer`, `Seller`, `Admin` extend `User`; `SingleItemListing`, `RescueBoxListing` extend `Listing`; all `Jdbc*Repository` extend `JdbcSupport`; custom exceptions extend `BusinessException`; `DemoClock` extends `java.time.Clock` |
| Polymorphism | `Listing.getPayablePrice()` (discounted single item vs fixed box price), `User.getHomePath()`, `FoodSafetyPolicy`, `PaymentMethod`, `DiscountStrategy`, `ExpiryListener` |
| Encapsulation | `Money` (never negative), `Order.addItem()` keeps totals consistent, `Product.setPricing()` keeps floor <= price, `Cart` stores ids and quantities only |
| Interfaces | `DiscountStrategy`, `FoodSafetyPolicy`, `PaymentMethod`, `Notifier`, `Repository<T>`, `ExpiryListener`, `StatusState<S>` |
| Immutable value objects | `Money`, `GeoPoint`, `PickupWindow`, `ExpiryWindow` (constructor validation, `equals`/`hashCode`/`toString`) |
| Overloading | `Money.of(int)`, `Money.of(String)`, `Money.of(BigDecimal)`; `TimeLadderDiscount(Duration)` / `(Duration, double)` |
| Overriding | `toString`, `equals`, `hashCode` on value objects; `getPayablePrice()` in each listing type |
| Copy constructor | `SingleItemListing(SingleItemListing template)` for relisting |
| Composition | `Product` owns its `Batch`es; `Order` owns its `OrderItem`s |
| Generics | `Repository<T>`, `StatusState<S extends Enum<S> & StatusState<S>>`, `JdbcSupport.query(..., RowMapper<T>)` |
| Custom exceptions | `ExpiredBatchException`, `InsufficientStockException`, `SellerNotVerifiedException`, `InvalidStateTransitionException` (plus `ValidationException`, `NotFoundException`) |
| Collections | `Cart` (`LinkedHashMap` listing id -> quantity), `SortOption` comparators for sorted deal lists, `EnumSet` of alert thresholds, `EnumMap` in factories, concurrent set of OTPs |
| Java Time API | UTC `Instant` storage, `Asia/Dhaka` display (`TimeUtil`), `Duration` for countdowns, ladder and holds |
| Multithreading | `BackgroundJobs` (single `ScheduledExecutorService`); atomic stock decrement `UPDATE batches SET quantity = quantity - ? WHERE id = ? AND quantity >= ?` checked by row count; optimistic `WHERE status = ?` order updates |

Each use is also marked in the source with a one-line comment naming the concept.

## Design patterns

| Pattern | Classes |
|---------|---------|
| Strategy | `DiscountStrategy` -> `TimeLadderDiscount`, `PercentageDiscount`, `FixedAmountDiscount`, `NoDiscount`; used by `DiscountEngine` and `SingleItemListing` |
| State | `SellerStatus`, `OrderStatus`, `BatchStatus`, `ListingStatus` implement `StatusState`; illegal moves throw `InvalidStateTransitionException` |
| Observer | `ExpiryEventPublisher` -> `ListingHider`, `ExpiryAlertNotifier` |
| Factory | `ListingFactory`, `FoodSafetyPolicyFactory`, `PaymentMethodFactory`, `DiscountEngine.strategyFor(...)` |
| Template method | `BaseServlet.service()`, `JdbcSupport` (connection handling around a `RowMapper`) |
| Facade | `CustomerAccountService` |
| Null object | `NoDiscount` |

---

## Database

`db/schema.sql` creates 19 tables (all `DATETIME` values are UTC):

| Table | Purpose |
|-------|---------|
| `users`, `customers`, `sellers` | one user table with a role column, plus role-specific columns |
| `shops`, `zones`, `saved_locations` | shops with coordinates and optional opening hours, named pickup zones (with locality and a "popular" flag), customer saved places |
| `product_images` | at most one photo per product (max 2 MB, `MEDIUMBLOB`); `source_url`, `credit`, `license` are filled only for imported freely licensed photos |
| `shop_images` | one logo and one cover photo per shop, stored after validation and re-encoding (max 2 MB, `MEDIUMBLOB`) |
| `products`, `batches` | a product has many batches (quantity, expiry, status); index on `expiry_at` |
| `listings` | single items and Rescue Boxes; `sell_until` already includes the food-safety cap and stop-selling buffer; index on `(shop_id, status)` |
| `discount_rules` | history of every seller discount decision |
| `orders`, `order_items` | reservations and pickups; `order_items.unit_price` is frozen at purchase time |
| `alert_log` | `UNIQUE (batch_id, threshold_hours)`: each alert exists once |
| `reports`, `audit_log`, `notifications`, `settings` | customer reports, admin decisions, in-app messages, platform settings (demo-clock offset, buffer, limits) |

A reservation is an order in status `HELD` with `hold_expires_at`, so there is no separate reservations table.

**Upgrading an existing database**: the files in `db/migrations/` are additive and safe to run more than once. `V4__shop_profile.sql` adds the shop opening-hour columns and the `shop_images` table (no existing row changes); run it before deploying a build that includes My Shop photos and hours:
```bash
mysql -u sheshbazar -p --default-character-set=utf8mb4 < db/migrations/V4__shop_profile.sql
```
`V5__product_images.sql` adds the `product_images` table (no existing row changes); run it before deploying a build with product photos:
```bash
mysql -u sheshbazar -p --default-character-set=utf8mb4 < db/migrations/V5__product_images.sql
```
A fresh install gets the same tables from `db/schema.sql`.

**Demo product photos**: `db/product-images/` holds one freely licensed photo per demo product, with `manifest.tsv` (product id, name, file, source, author, licence) and `CREDITS.md`. The importer adds a photo only where the product with that id still has the same name and has no photo yet, so it never replaces a seller's own photo and changes nothing else (prices, stock, batches, listings). It is safe to repeat; `--dry-run` only checks the files:
```bash
mvn -q package -DskipTests
java -cp "target/classes;target/sheshbazar/WEB-INF/lib/*" com.sheshbazar.tools.ImportProductImages db/product-images
```
(use `:` instead of `;` in the class path on Linux/macOS). It uses the same `DB_URL` / `DB_USER` / `DB_PASSWORD` or `db.properties` as the app.

---

## Running locally (without Docker)

Requirements: JDK 17 or newer, Maven 3.9+, MySQL 8, Apache Tomcat 10.1.

1. **Create the database and an app user** (as MySQL root):
   ```sql
   CREATE DATABASE sheshbazar CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'sheshbazar'@'localhost' IDENTIFIED BY 'choose-a-password';
   GRANT ALL PRIVILEGES ON sheshbazar.* TO 'sheshbazar'@'localhost';
   ```
2. **Load schema and seed data** (the last file adds the DIU-area demo shops):
   ```bash
   mysql -u sheshbazar -p --default-character-set=utf8mb4 < db/schema.sql
   mysql -u sheshbazar -p --default-character-set=utf8mb4 < db/seed.sql
   mysql -u sheshbazar -p --default-character-set=utf8mb4 < db/migrations/V3__diu_demo_shops.sql
   ```
3. **Configure**: copy `db.properties.example` to `src/main/resources/db.properties` (git-ignored) and set the password. Environment variables `DB_URL`, `DB_USER`, `DB_PASSWORD`, `APP_DEV_MODE` override the file.
4. **Build and test**:
   ```bash
   mvn clean package
   ```
5. **Deploy**: copy `target/sheshbazar.war` to Tomcat's `webapps/ROOT.war` and start Tomcat. Open <http://localhost:8080/>.

**Upgrading an existing database** (created before the map/DIU update): run the non-destructive migration once. It adds two zone columns and the DIU zone and is safe to repeat:
```bash
mysql -u sheshbazar -p --default-character-set=utf8mb4 < db/migrations/V2__zone_locality_popular_diu.sql
```
Existing Docker volumes need the same file: `docker compose exec -T db mysql -uroot -p sheshbazar < db/migrations/V2__zone_locality_popular_diu.sql`.

**Map and place search** need internet access. Map tiles come from OpenStreetMap's standard tile server, following its [tile usage policy](https://operations.osmfoundation.org/policies/tiles/): every tile request carries the site's `Referer` (`assets/js/map-tiles.js`; without it OpenStreetMap answers with a "403 Access blocked" image), the "© OpenStreetMap contributors" attribution is shown on every map, tiles are cached normally by the browser, and low-data mode loads no tiles until asked. That server is volunteer-run and meant for light use only: for a busy or commercial deployment, create an account with a tile provider (for example Stadia Maps or MapTiler) and set `MAP_TILE_URL`, `MAP_TILE_SUBDOMAINS`, `MAP_TILE_ATTRIBUTION` and `MAP_TILE_MAX_ZOOM` (environment, or `map.tileUrl` etc. in `db.properties`); the Content-Security-Policy follows `MAP_TILE_URL` automatically. Typing in the location search shows live suggestions from SheshBazar pickup zones (`/api/geo/suggest`, local only, e.g. "DIU"); the full place search runs only on Enter / Search, because the Nominatim usage policy does not allow autocomplete. Place search and addresses go through the app's own `/api/geo/*` endpoints to OpenStreetMap Nominatim (throttled to 1 request/second, cached, identified by `GEOCODER_USER_AGENT`). Point `GEOCODER_URL` at another Nominatim-compatible service for heavier use.

## Running with Docker

```bash
cp .env.example .env      # then edit the passwords in .env
docker compose up --build
```

Open <http://localhost:8080/>. MySQL data is kept in the `db-data` volume; schema and seed load only on the first start. To start over: `docker compose down -v` and run again.

---

## Seed accounts (development only)

| Role | Login | Password | Notes |
|------|-------|----------|-------|
| Admin | `sakib@sheshbazar.test` | *not published* | log in at **/admin-login** |
| Seller | `seller@sheshbazar.test` | *not published* | Golden Crust Bakery (verified); has a waiting pickup with code **482913** |
| Seller | `shirin@sheshbazar.test` | *not published* | Nobanno Grocery (verified) |
| Seller | `tanvir@sheshbazar.test` | *not published* | FreshMart Supermarket (verified) |
| Seller | `kamal@sheshbazar.test` | *not published* | Ruchi Kitchen, restaurant near the campus zone (verified) |
| Seller | `nasima@sheshbazar.test` | *not published* | Moynamoti Sweets (verified) |
| Seller | `jahid@sheshbazar.test` | *not published* | Bhai Bhai Store (**pending** verification) |
| Customer | `customer@sheshbazar.test` | *not published* | has savings history |
| Customer | `nafis@sheshbazar.test` | *not published* | |
| Customer | `sumaiya@sheshbazar.test` | *not published* | |
| Customer | `arif@sheshbazar.test` | *not published* | |
| Customer | `farhana@sheshbazar.test` | *not published* | 3 no-shows: Cash on Pickup turned off |
| Demo seller (DIU area) | `demo.smartcitybakery@sheshbazar.test` | *not published* | Smart City Bakery (Demo), ~0.45 km from DIU |
| Demo seller (DIU area) | `demo.campusbites@sheshbazar.test` | *not published* | Campus Bites Kitchen (Demo), ~0.5 km |
| Demo seller (DIU area) | `demo.khaganfresh@sheshbazar.test` | *not published* | Khagan Bazar Fresh Grocery (Demo), ~1.1 km |
| Demo seller (DIU area) | `demo.akranmishti@sheshbazar.test` | *not published* | Akran Bazar Mishti Ghar (Demo), ~2.6 km |

The four DIU-area demo shops come from `db/migrations/V3__diu_demo_shops.sql`: real OpenStreetMap points around Daffodil Smart City (Paragram - Khagan Bazar road, Sapphire Resort Road, Khagan Bazar, Akran Bazar), 15 products and discounted listings. It only adds rows, never changes existing ones, and is safe to repeat: the same day it adds nothing; on a later day it adds a fresh day's batches (older ones simply expire). Choose **Daffodil International University** as your location to see them.

Login also works with the mobile number. Seed data has 8 zones (including the Dhaka University TSC Gate campus zone), 28 products, 29 batches, 28 listings (2 Rescue Boxes) and expiry times relative to the moment the seed is loaded, so several items are always close to expiry. Re-run `db/seed.sql` and then `db/migrations/V3__diu_demo_shops.sql` to reset the demo.

---

## Demo clock

1. Log in at `/admin-login` and open **Demo clock** in the admin menu.
2. Press **+1 hour**, **+6 hours** or **+24 hours**. Application time moves forward and the background jobs run immediately:
   - expired batches disappear from customers and sellers get a notification,
   - expiry alerts are raised (once per batch and threshold),
   - unpaid 15-minute holds are released and their stock goes back on sale,
   - discount suggestions move up the time ladder.
3. A yellow banner on every page shows that time is shifted. **Back to real time** removes the offset (expired items stay expired; reload `db/seed.sql` for a fresh demo).

The same page sets the platform stop-selling buffer.

A suggested demo flow: register a seller, approve it as admin, add a product and a batch that expires in a few hours, publish it, accept the suggested discount, order it as a customer, pay with Cash on Pickup, confirm the pickup code as the seller, check the customer's savings, then jump the clock to watch another batch expire.

---

## Tests

```bash
mvn test
```

142 JUnit 5 tests cover the discount engine (every strategy, the ladder, stock pressure, the price floor), expiry logic and the stop-selling buffer, all food-safety policies, stock reservation (two concurrent buyers for the last unit), state transitions, alert uniqueness (including concurrent scans), Haversine distance and bounding boxes, the no-show policy, validation, order totals, the free-cancellation rule, pickup windows (full Dhaka date-times, overnight windows shown with both dates), live location suggestions, URL role rules, open-redirect protection, HTML escaping of message arguments and the Content-Security-Policy CDN allow-list, shop opening hours (including overnight), image upload validation (type by content, size, pixel limits, metadata removal), account and password-change rules (including the lock after five wrong passwords), product photos (optional on create, owner-only upload/remove, the safe import of demo photos), the map tile Content-Security-Policy source and the English/Bangla bundles. `JdbcStockDecrementTest` also runs the real SQL against MySQL when a database is configured, and skips itself otherwise. It inserts a temporary "JUnit stock probe" product and deletes it afterwards, so point `DB_URL` at a test copy of the database (not the one with real data) before running `mvn test`.

## Security

PBKDF2-HMAC-SHA256 password hashing; prepared statements only; all output escaped; CSRF token on every POST; session id changed at login and invalidated at logout; HttpOnly, SameSite=Lax session cookie (Secure when `APP_SECURE_COOKIES=true`); role checks in a servlet filter; separate admin login URL; lockout after 5 failed logins; prices and quantities always recomputed on the server; strict Content-Security-Policy.

---

## Screenshots

*Placeholder: add screenshots of the customer home, product page, seller dashboard, discount page and admin demo clock here.*

---

## Known limitations

- OTP is a development fallback (code shown on screen); no SMS is sent.
- Online payment is simulated; no real payment gateway.
- One photo per product (no gallery). Product details (name, prices) cannot be edited after creation; only the photo can be changed.
- Rescue boxes have no photo of their own, so their cards (like products without a photo) show no image.
- Shop opening hours are one daily range (no per-weekday hours or holidays) and are informational: pickup windows are still set per listing.
- Rejecting a discount suggestion hides it until the next ladder step; there is no "never suggest" option.
- The demo clock only moves forward; going back to real time does not un-expire items.
- Distance is straight-line (Haversine), not road distance.
- Map search uses the public OpenStreetMap Nominatim service, which allows light use only; a busy deployment should use its own or a commercial geocoder (`GEOCODER_URL`). Without internet the map is unavailable, but zones still work.
- The DIU-area demo shops are fictional (marked "(Demo)"); their batches expire like any others, so re-run migration V3 on a later day to refresh them.
- The Docker setup was written and checked statically but was not run on the build machine (Docker was not installed there).

## Future scope

- Real mobile OTP and SMS notifications (the `Notifier` interface is ready for an SMS implementation).
- bKash and Nagad payments as new `PaymentMethod` implementations.
- NGO accounts and food donations for items that do not sell.
- Image upload for shops and products.
- Seller trust score (separate from verification), ratings and reviews.
- Native mobile app using the same services.
