# SheshBazar architecture

Technical reference for developers: layering, how the OOP concepts and design patterns map to the code, and the database.
For setup and usage see the [README](../README.md); for production see [DEPLOYMENT.md](DEPLOYMENT.md).

---

## Layers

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
