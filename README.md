# SheshBazar

**Save More. Waste Less. Share Better.**

A batch-aware food rescue and discount marketplace for Bangladesh, built with object-oriented Java (Jakarta Servlet/JSP, JDBC and MySQL).

![Java 17](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)
![Jakarta EE](https://img.shields.io/badge/Jakarta%20Servlet-6-1f6feb)
![Tomcat 10.1](https://img.shields.io/badge/Tomcat-10.1-F8DC75?logo=apachetomcat&logoColor=black)
![MySQL 8](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
[![CI](https://github.com/arsakib299/sheshbazar-food-rescue-marketplace/actions/workflows/ci.yml/badge.svg)](https://github.com/arsakib299/sheshbazar-food-rescue-marketplace/actions/workflows/ci.yml)
![Tests](https://img.shields.io/badge/JUnit%205-188%20tests-25A162)
![Languages](https://img.shields.io/badge/UI-English%20%7C%20বাংলা-orange)
![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)

SheshBazar ("shesh" means "last" in Bangla) helps shops sell food that is close to its expiry date instead of throwing it away.
Sellers list individual **batches** with real expiry times, the system **suggests a discount** as time runs out, and the seller decides.
Customers nearby order the food, pay in cash at pickup or with a simulated online payment, and collect it with a **6-digit pickup code**.

> A solo university Java OOP course project: plain Jakarta Servlets, JSP and JDBC, with no Spring, no JPA/Hibernate and no front-end framework.

### 🌐 Live Demo: **[sheshbazar.onrender.com](https://sheshbazar.onrender.com)**

[Home](https://sheshbazar.onrender.com) · [Browse deals](https://sheshbazar.onrender.com/deals) · [Log in](https://sheshbazar.onrender.com/login) · [Admin login](https://sheshbazar.onrender.com/admin-login)

Hosted on Render's free plan with a TiDB Cloud (MySQL-compatible) database. After about 15 minutes without visitors the
site sleeps, so the first visit can take up to a minute to load.

---

## Contents

- [Screenshots](#screenshots)
- [Features](#features)
- [Tech stack](#tech-stack)
- [Project structure](#project-structure)
- [Getting started](#getting-started)
- [Demo accounts](#demo-accounts)
- [Configuration](#configuration)
- [Tests](#tests)
- [Security](#security)
- [Documentation](#documentation)
- [Known limitations and roadmap](#known-limitations-and-roadmap)
- [Credits and licence](#credits-and-licence)

---

## Screenshots

| Home | All deals |
|---|---|
| ![Home page](docs/screenshots/01-home.png) | ![All deals with filters](docs/screenshots/02-all-deals.png) |
| **Deal details**: countdown, pickup window, photo credit | **Order**: 6-digit pickup code |
| ![Deal details](docs/screenshots/03-deal-details.png) | ![Order with pickup code](docs/screenshots/05-order-pickup-code.png) |
| **Seller dashboard**: discount suggestions and today's actions | **Admin dashboard** |
| ![Seller dashboard](docs/screenshots/07-seller-dashboard.png) | ![Admin dashboard](docs/screenshots/08-admin-dashboard.png) |
| **Pickup location** on OpenStreetMap (map © OpenStreetMap contributors) | **Your Impact** tracker |
| ![Location picker with map](docs/screenshots/04-location-map.png) | ![Customer account](docs/screenshots/06-customer-impact.png) |

**Flash rescue deals and Rescue Boxes**: 40%+ discounts, and fixed-price surprise boxes drawn in their category colour

![Flash rescue deals and Rescue Boxes on the home page](docs/screenshots/11-flash-deals-rescue-boxes.png)

<p>
  <img src="docs/screenshots/09-mobile-home-bangla.png" alt="Mobile home page in Bangla" width="260">
  &nbsp;
  <img src="docs/screenshots/10-mobile-deals.png" alt="Mobile deals page" width="260">
</p>

*Mobile layout, in Bangla and English. All screenshots show demo data.*

---

## Features

**Customers** (guests can browse; ordering needs an account)
- Home page with location, search with live suggestions, categories, nearby deals, expiring soon, flash deals, Rescue Boxes and popular stores.
- Filters (category, single item or Rescue Box, distance 1 / 3 / 5 / 10 km) and sorting (nearest, highest discount, expiring soonest).
- Location by pickup zone, popular places, saved places (Home, University, Office) or an interactive **OpenStreetMap** map with place search, draggable pin and "use my location".
- Deal page with live countdown, regular and discounted price, pickup window (both dates when it crosses midnight) and shop address.
- Cart → **Review your order** → 15-minute stock hold → **Cash on Pickup** or simulated online payment → pickup code.
- **Cancel order** until the pickup window starts; stock goes back exactly once and online payments are marked refunded.
- Order history, **Your Impact** tracker (money saved, items saved, completed orders) and reports about unsafe food or wrong expiry.

**Sellers**
- Registration with e-mail verification (a one-time 6-digit code); publishing unlocks after admin approval. The admin is e-mailed when a new seller is ready and can approve from the e-mail (signed link, confirmed with a button).
- **Platform commission** (default 10%, admin-configurable 0-30%): taken from the seller's share when an order is completed and fixed on the order. Customers pay the shop, so each seller pays the month's commission to the platform at the end of the month (bKash, cash or bank, as agreed with the admin). Sellers see their monthly Earnings and the commission due; the admin Revenue page shows commission today / this month / all time, what each shop still owes, and a Mark paid button (with a note such as a bKash TrxID) that notifies the seller and is audit-logged.
- Order e-mails: the customer gets the pickup code, shop address, pickup time and items (in their language; the code also stays in the app), the seller gets the new order without the code.
- Forgot password for customers and sellers (never for the admin): a one-time code is e-mailed, then the code and a new password set it (the page never reveals who has an account; a new code at most once a minute).
- Products with many batches, each with its own quantity and expiry; expired batches disappear automatically.
- Expiry alerts (3 days, 1 day, 12 h, 6 h), sent once per batch and threshold.
- **Hybrid discounts**: the system suggests, the seller accepts, adjusts, rejects or sets a custom percentage or amount; the minimum price is never crossed.
- Today's actions, Rescue Boxes, relisting, pickup confirmation by code and no-show marking.
- **My Shop**: logo and cover photo, opening hours, map preview, profile and password change, notifications. Optional **product photos**.

**Admins** (separate login URL)
- Seller verification (approve, reject, request information, suspend, reinstate), all recorded in an audit log.
- Listing moderation (three customer reports pause a listing), customer management, order monitoring and platform metrics.
- **Demo clock**: fast-forward application time to show expiry, alerts and hold release live.

**Everywhere**: English and Bangla, mobile-first layout (tested at 360 px), low-data mode, accessible markup and friendly empty and error states.

---

## Tech stack

| Layer | Technology |
|-------|------------|
| Language | Java 17 (`--release 17`; runs on 17, 21 and later) |
| Web | Jakarta Servlet 6, JSP 3.1, JSTL 3 (no scriptlets) |
| Server | Apache Tomcat 10.1 |
| Data | MySQL 8, JDBC with prepared statements, HikariCP |
| Front end | HTML5, CSS3, vanilla JavaScript, Bootstrap 5.3, Bootstrap Icons, Leaflet + OpenStreetMap |
| Build and tests | Maven, JUnit 5 |
| Packaging | Docker, Docker Compose |

Architecture: **MVC + Service + Repository**, wired by hand in one composition root. The OOP concept map, design patterns (Strategy, State, Observer, Factory, Template Method and more) and the database schema are documented in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

---

## Project structure

```
SheshBazar/
├── src/main/java/com/sheshbazar/
│   ├── controller/     servlets (customer, seller, admin, API)
│   ├── service/        business rules, payments, notifications, expiry events
│   ├── repository/     repository interfaces + JDBC implementations
│   ├── model/          domain classes, value objects, status state machines
│   ├── strategy/       discount strategies and the discount engine
│   ├── policy/         food-safety, no-show and report policies
│   ├── filter/         security headers, CSRF, language, authentication
│   ├── scheduler/      background expiry scan and hold release
│   ├── config/         composition root and configuration
│   ├── util/ exception/ tools/
├── src/main/resources/ messages_en / messages_bn bundles, db.properties (git-ignored)
├── src/main/webapp/    JSP views, tags, CSS, JavaScript
├── src/test/java/      JUnit 5 tests
├── db/                 schema.sql, seed.sql, migrations/, product-images/
├── docs/               architecture, deployment, screenshots, project logs
├── Dockerfile, docker-compose.yml
├── LICENSE             MIT
└── pom.xml
```

---

## Getting started

### Option A: Docker

```bash
cp .env.example .env      # then set your own passwords in .env
docker compose up --build
```

Open <http://localhost:8080/>. The schema and seed data load on the first start (volume `db-data`). To start over: `docker compose down -v`.

### Option B: Local (Tomcat + MySQL)

Requirements: JDK 17+, Maven 3.9+, MySQL 8, Apache Tomcat 10.1.

1. **Create the database and an application user** (as MySQL root):
   ```sql
   CREATE DATABASE sheshbazar CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'sheshbazar'@'localhost' IDENTIFIED BY 'choose-a-strong-password';
   GRANT ALL PRIVILEGES ON sheshbazar.* TO 'sheshbazar'@'localhost';
   ```
   (Fine for local development. In production, use a separate account with only `SELECT, INSERT, UPDATE, DELETE`; see [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md).)
2. **Load the schema and demo data** (the last file adds four demo shops near Daffodil International University):
   ```bash
   mysql -u sheshbazar -p --default-character-set=utf8mb4 < db/schema.sql
   mysql -u sheshbazar -p --default-character-set=utf8mb4 < db/seed.sql
   mysql -u sheshbazar -p --default-character-set=utf8mb4 < db/migrations/V3__diu_demo_shops.sql
   ```
3. **Configure**: copy `db.properties.example` to `src/main/resources/db.properties` (git-ignored) and set the database password.
4. **Build** (runs the tests, see [Tests](#tests)):
   ```bash
   mvn clean package
   ```
5. **Deploy**: copy `target/sheshbazar.war` to Tomcat's `webapps/ROOT.war`, start Tomcat and open <http://localhost:8080/>.

**Upgrading an existing database**: apply the additive migrations in `db/migrations/` in order (V2, V4, V5; V3 is demo data) before deploying a newer build. See [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md).

**Demo product photos** (optional): freely licensed photos for the demo products can be imported with
`java -cp "target/classes;target/sheshbazar/WEB-INF/lib/*" com.sheshbazar.tools.ImportProductImages db/product-images`
(use `:` instead of `;` on Linux/macOS; add `--dry-run` to check the files first). It only adds missing photos and never replaces a seller's own.
A database upgraded with migration V5 starts with no photos, so run the import there too. See
[Demo product photos in docs/DEPLOYMENT.md](docs/DEPLOYMENT.md#demo-product-photos) for the dry run, import and verification steps.

---

## Demo accounts

The seed data creates these accounts (all on the reserved `.test` domain):

| Role | Login | Notes |
|------|-------|-------|
| Admin | `sakib@sheshbazar.test` | log in at **/admin-login** |
| Seller | `seller@sheshbazar.test` | Golden Crust Bakery, verified, with a waiting pickup |
| Seller | `shirin@`, `tanvir@`, `kamal@`, `nasima@sheshbazar.test` | verified shops (grocery, supermarket, restaurant, sweets) |
| Seller | `jahid@sheshbazar.test` | Bhai Bhai Store, **pending** verification |
| Customer | `customer@sheshbazar.test` | has an order and savings history |
| Customer | `nafis@`, `sumaiya@`, `arif@`, `farhana@sheshbazar.test` | `farhana@` has 3 no-shows (Cash on Pickup turned off) |
| Demo sellers | `demo.smartcitybakery@`, `demo.campusbites@`, `demo.khaganfresh@`, `demo.akranmishti@sheshbazar.test` | four "(Demo)" shops near DIU |

**Passwords are not published in this repository.** Developers get the seed passwords privately (kept in a git-ignored `DEMO_CREDENTIALS.local.md`).
You can always register your own customer and seller accounts in the app; in development mode the e-mail verification code is also shown on screen.
Login also works with the account's mobile number. Choose **Daffodil International University** as your location to see the DIU demo shops.

> Any public deployment must use different passwords: change every seed password or do not load seed data. See the [production checklist](docs/DEPLOYMENT.md#5-production-security-checklist).

**Demo clock**: as admin, open **Demo clock** and press +1 h / +6 h / +24 h to watch batches expire, alerts fire and unpaid holds release. **Back to real time** removes the offset.

---

## Configuration

Environment variables override `db.properties`:

| Variable | Purpose |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD`, `DB_POOL_SIZE` | database connection |
| `APP_DEV_MODE` | `true` shows the e-mail verification code on screen (development only; **`false` in production**) |
| `GMAIL_CLIENT_ID`, `GMAIL_CLIENT_SECRET`, `GMAIL_REFRESH_TOKEN`, `MAIL_FROM` | e-mail verification codes sent from the site's Gmail through the Gmail API (free, HTTPS). `BREVO_API_KEY` is the alternative. Without either, codes go to the in-app notifications |
| `APP_SECURE_COOKIES` | `true` when served over HTTPS |
| `MAP_TILE_URL`, `MAP_TILE_SUBDOMAINS`, `MAP_TILE_ATTRIBUTION`, `MAP_TILE_MAX_ZOOM` | map tile provider (the Content-Security-Policy follows it) |
| `GEOCODER_URL`, `GEOCODER_USER_AGENT` | place search service (OpenStreetMap Nominatim by default) |

Maps use OpenStreetMap's volunteer tile server and Nominatim, following their usage policies (attribution, `Referer`, no autocomplete against Nominatim, 1 request/second). A busy deployment should use a tile provider and its own geocoder.

---

## Tests

```bash
mvn test
```

188 JUnit 5 tests cover the discount engine and price floor, expiry logic and food-safety policies, stock reservation with concurrent buyers, state transitions, alert uniqueness, pickup windows, cancellation rules, distance calculations, validation, role rules and open-redirect protection, HTML escaping and the Content-Security-Policy, image upload validation, password rules and the English/Bangla bundles.

> `JdbcStockDecrementTest` runs real SQL when a database is configured (it adds and removes a temporary probe product). Point `DB_URL` at a **test** database before running the tests; without a database it skips itself.

---

## Security

PBKDF2-HMAC-SHA256 password hashing (210,000 iterations) · prepared statements only · HTML-escaped output, including message arguments · CSRF token on every POST · session id renewed at login and invalidated at logout · HttpOnly, SameSite session cookie (Secure with `APP_SECURE_COOKIES`) · role checks in a servlet filter and a separate admin login · lockout after 5 failed logins · prices and stock always recomputed on the server · strict Content-Security-Policy limited to the exact CDN files in use.

Secrets never belong in Git: `db.properties`, `.env`, local credential files, keys and SQL backups are git-ignored.

---

## Documentation

| Document | Contents |
|---|---|
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | layers, OOP concept map, design patterns, database tables and migrations |
| [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md) | Tomcat production deployment, configuration, backups, rollback and security checklist |
| [docs/UX_REVIEW.md](docs/UX_REVIEW.md) | UX review notes |
| [docs/BUILD_LOG.md](docs/BUILD_LOG.md) | development log by phase |
| [docs/AUDIT_PROGRESS.md](docs/AUDIT_PROGRESS.md) | QA and pre-release audit checklist |

---

## Known limitations and roadmap

**Limitations**
- No SMS gateway (SMS costs money): accounts are verified by e-mail instead. Without an e-mail provider configured, or if sending fails, the code goes to the in-app notifications.
- Online payment is simulated.
- One photo per product; product name and prices cannot be edited after creation.
- Shop opening hours are one daily range and informational only.
- Distance is straight-line (Haversine), not road distance.
- The demo clock only moves forward.
- The Docker setup is checked statically but has not been run end to end.

**Roadmap**
- SMS notifications (the `Notifier` interface is ready for an SMS implementation).
- bKash and Nagad payments as new `PaymentMethod` implementations.
- NGO accounts and donations for unsold food.
- Seller trust score, ratings and reviews.
- A native mobile app on the same services.

---

## Credits and licence

- Demo product photos: Wikimedia Commons contributors, under CC BY, CC BY-SA and CC0 licences. Author, source and licence for every photo are in [db/product-images/manifest.tsv](db/product-images/manifest.tsv) and [CREDITS.md](db/product-images/CREDITS.md), and shown on each deal page.
- Map data © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors; maps by [Leaflet](https://leafletjs.com/).
- UI built with [Bootstrap](https://getbootstrap.com/) and [Bootstrap Icons](https://icons.getbootstrap.com/); fonts Inter and Hind Siliguri.

**Licence**: the source code is released under the [MIT License](LICENSE). The demo product photos are **not** covered by it: they keep their own Creative Commons licences (see the credits above).
