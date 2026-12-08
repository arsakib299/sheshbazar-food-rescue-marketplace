# Deploying SheshBazar to production

A checklist for running SheshBazar on Apache Tomcat 10.1 with MySQL 8. It assumes you have already run the app
locally (see the [README](../README.md)). Nothing here contains real hosts or credentials: use your own.

---

## 1. Requirements

| Component | Version | Notes |
|---|---|---|
| Java | 17 or newer | the WAR is compiled with `--release 17` |
| Apache Tomcat | 10.1.x | Jakarta Servlet 6; Tomcat 9 and older will **not** work |
| MySQL | 8.0 | InnoDB, `utf8mb4` / `utf8mb4_unicode_ci` |
| Memory | 384–512 MB heap for Tomcat | photo uploads are resized in memory |
| Internet access | for OpenStreetMap tiles and place search | zones and deals still work without it |

## 2. Configuration

Settings come from environment variables first, then from `src/main/resources/db.properties` packaged in the WAR
(copy `db.properties.example`; the file is git-ignored). Prefer environment variables in production, so the WAR
contains no credentials.

| Variable | Property | Production value |
|---|---|---|
| `DB_URL` | `db.url` | JDBC URL of the production database |
| `DB_USER` / `DB_PASSWORD` | `db.user` / `db.password` | a dedicated account (see section 5) |
| `DB_POOL_SIZE` | `db.poolSize` | default 10 |
| `APP_DEV_MODE` | `app.devMode` | **`false`** (in dev mode the e-mail verification code is also shown on screen) |
| `APP_SECURE_COOKIES` | `app.secureCookies` | `true` when the site is served over HTTPS |
| `MAP_TILE_URL`, `MAP_TILE_SUBDOMAINS`, `MAP_TILE_ATTRIBUTION`, `MAP_TILE_MAX_ZOOM` | `map.*` | a tile provider account for busy sites (the CSP follows `MAP_TILE_URL`) |
| `GEOCODER_URL`, `GEOCODER_USER_AGENT` | `geocoder.url`, `geocoder.userAgent` | your own Nominatim-compatible service for heavier use; a user agent that identifies your site |
| `APP_SCANNER_SECONDS` | `app.scannerSeconds` | how often the expiry / hold scanner runs (default 30) |
| `GMAIL_CLIENT_ID` / `GMAIL_CLIENT_SECRET` / `GMAIL_REFRESH_TOKEN` | `mail.gmail*` | Gmail API: OAuth client of a Google Cloud project and a refresh token for the `gmail.send` scope (send only). Preferred over Brevo when set. Secrets: environment only |
| `BREVO_API_KEY` | `mail.brevoApiKey` | API key from Brevo (free plan: 300 e-mails a day) for e-mail verification codes. Secret: environment only |
| `MAIL_FROM` / `MAIL_FROM_NAME` | `mail.from` / `mail.fromName` | the Gmail account (Gmail API) or the sender address verified in Brevo (*Senders*); name defaults to SheshBazar. Without key and sender, codes go to the in-app notifications |
| `ADMIN_NOTIFY_EMAIL` | `app.adminNotifyEmail` | where admin alerts go (default: `MAIL_FROM`). When a new seller verifies their e-mail, the admin gets the details and a signed **Approve** link (works 7 days; the page still asks for a button press, so mail scanners cannot approve) |
| `APP_SECRET` | `app.secret` | optional key for signed e-mail links; without it a key derived from `DB_PASSWORD` is used (changing either makes old links invalid) |
| `APP_DEMO_RESTOCK` | `app.demoRestock` | **`false`** for a real marketplace (default). `true` only on a public demo: ended demo deals are listed again (see section 5) |

On a Windows Tomcat service the variables are set with Procrun, for example
`Tomcat10.exe //US//Tomcat10 ++Environment APP_DEV_MODE=false`; they take effect at the next service start.
The startup log confirms the mode: `SheshBazar started (devMode=false)`.

## 3. Database

- **New installation**: run `db/schema.sql`. Load `db/seed.sql` and `db/migrations/V3__diu_demo_shops.sql`
  **only** for a demo site: they create demo accounts whose passwords are known to developers.
- **Existing installation**: apply the migrations in `db/migrations/` that the database does not have yet, in order,
  **before** deploying a WAR that needs them. All of them are additive and safe to run twice:

| Migration | Adds | Needed by |
|---|---|---|
| `V2__zone_locality_popular_diu.sql` | zone locality / popular columns, DIU zone | the map and popular places |
| `V3__diu_demo_shops.sql` | demo shops near DIU (data only) | demo sites only |
| `V4__shop_profile.sql` | shop opening hours, `shop_images` | My Shop photos and hours |
| `V5__product_images.sql` | `product_images` | product photos (deal, order and product pages) |
| `V6__email_verified.sql` | `users.email_verified` (accounts that verified their mobile keep a verified status) | e-mail verification; apply **before** deploying the WAR that reads it |
| `V7__commission.sql` | `orders.commission_rate`, `orders.commission` (NULL for orders completed before) | platform commission; apply **before** deploying the WAR that reads it |
| `V8__commission_payments.sql` | `commission_payments` (one row per shop and month) | recording commission paid by shops; apply **before** deploying the WAR that reads it |
| `V9__favourite_shops.sql` | `favourite_shops`, `deal_email_optouts` | favourite shops and new-deal alerts; apply **before** deploying the WAR that reads them |
| `V10__shop_reviews.sql` | `shop_reviews` (one per completed order) | ratings and reviews; apply **before** deploying the WAR that reads it |
| `V11__box_schedules.sql` | `box_schedules` | daily Rescue Boxes; apply **before** deploying the WAR that reads it |
| `V12__dietary_tags.sql` | `products`, `listings`, `box_schedules` | `dietary_tags` column (diet and allergen tags); apply **before** deploying the WAR that reads it |
| `V13__referrals.sql` | `users.referral_code`, `users.referred_by`, `referral_rewards`, `commission_waivers` | invite links and commission-free months; apply **before** deploying the WAR that reads them |
| `V14__push_subscriptions.sql` | `push_subscriptions` | phone and browser notifications (Web Push); apply **before** deploying the WAR that reads it |
| `V15__pickup_reminders.sql` | `orders.pickup_reminded_at` | one "pickup ends soon" reminder per order; apply **before** deploying the WAR that reads it |
| `V16__weekly_reports.sql` | `seller_weekly_reports`, `shops.weekly_report_email` | sellers' Monday report e-mail (sent once per week, can be turned off); apply **before** deploying the WAR that reads them |
| `V17__change_requests.sql` | `change_requests` | admin approval when a verified shop changes its name, type, address or owner name; apply **before** deploying the WAR that reads it |
| `V18__review_prompts_onboarding.sql` | `orders.review_prompted_at`, `shops.poster_opened_at` | one "how was your food?" rating prompt per collected order; the poster step of the new-shop checklist; apply **before** deploying the WAR that reads it |

Every migration file starts with `USE sheshbazar;`, so it always targets the database named `sheshbazar`.
Run DDL with a short lock timeout, e.g. `--init-command="SET SESSION lock_wait_timeout=10"`.

### Demo product photos

`V5` creates an **empty** `product_images` table. On a site that uses the demo seed data, load the freely licensed
demo photos from `db/product-images/` (43 photos, listed in `manifest.tsv`) **after** `V5`, or every deal card
falls back to the layout without a picture. A production database without the demo seed data does not need this:
sellers upload their own photos.

The importer is `com.sheshbazar.tools.ImportProductImages`. It uses the same database settings as the application
(`DB_URL`, `DB_USER`, `DB_PASSWORD` or `db.properties`), so check which database they point to before running it.
It needs a build (`mvn package`) for `target/classes` and `target/sheshbazar/WEB-INF/lib`. Use `;` in the class
path on Windows and `:` on Linux/macOS.

1. **Back up the database** (section 4, step 1).
2. **Dry run**: checks that `manifest.tsv` and every photo file can be read. It writes nothing and does not open the products:
   ```bash
   java -cp "target/classes;target/sheshbazar/WEB-INF/lib/*" com.sheshbazar.tools.ImportProductImages db/product-images --dry-run
   ```
   Expect 43 `CHECK` lines and no `REJECTED` or `SKIP` lines.
3. **Import**:
   ```bash
   java -cp "target/classes;target/sheshbazar/WEB-INF/lib/*" com.sheshbazar.tools.ImportProductImages db/product-images
   ```
   Each photo prints one result: `SAVED` (added), `ALREADY_HAS_IMAGE` (the product already has a photo; a seller's
   own photo is never replaced), `NAME_MISMATCH` (the product with that id has a different name; skipped) or
   `NO_SUCH_PRODUCT`. On a freshly seeded database expect `Summary: {SAVED=43}`. Only `product_images` is written:
   prices, stock, batches and listings are not touched. Running it again is safe (`ALREADY_HAS_IMAGE`).
4. **Verify**:
   ```sql
   SELECT COUNT(*) FROM product_images;   -- 43 on a seeded demo database
   ```
   Then open `/deals`: every card shows its own product's photo, and each deal page shows the photo credit.
   Photos of shops that are not verified yet are hidden from the public by design; they appear once the shop is approved.

To undo an import on a database that had no photos before, delete the imported rows from `product_images` or
restore the backup.

## 4. Release procedure

1. **Back up the database** to a file and test that it restores:
   `mysqldump --single-transaction --routines --triggers --events --hex-blob --default-character-set=utf8mb4 --set-gtid-purged=OFF sheshbazar > backup.sql`
   (omit `--databases`, so the file has no `USE` line and every restore names its target).
   Restore it into a scratch database, compare row counts and `CHECKSUM TABLE`, then drop the scratch database.
2. **Keep a copy of the currently deployed `webapps/ROOT.war`** for an application rollback.
3. Apply any new migrations (section 3).
4. Build: `mvn clean package` (runs the unit tests; point `DB_URL` at a test database, see the README).
5. **Demo sites only**: if `product_images` is empty after `V5`, import the demo product photos
   (section 3, "Demo product photos": dry run, import, verify).
6. Stop Tomcat, delete `webapps/ROOT` and `work/Catalina/localhost/ROOT` (this also clears saved sessions),
   copy `target/sheshbazar.war` to `webapps/ROOT.war`, start Tomcat.
7. Smoke test: home, deals (including product photos on the cards), a deal page, customer / seller / admin login
   and dashboards, and the Tomcat logs (`catalina.*.log`, `localhost.*.log`) for `SEVERE` entries.

**Rollback**: stop Tomcat, put the saved `ROOT.war` back, delete the unpacked folders, start Tomcat.
Additive migrations can normally stay (older builds ignore new tables). Restore the database backup only if data was damaged.

## 5. Hosting on Render with TiDB Cloud

The repository contains a [Render Blueprint](../render.yaml): one free Docker web service built from the
[Dockerfile](../Dockerfile). The database is external, e.g. a TiDB Cloud Starter cluster (MySQL-compatible).

- **Create**: Render dashboard → *New* → *Blueprint* → select this repository. Render asks for the three secret
  values (`DB_URL`, `DB_USER`, `DB_PASSWORD`); the other variables come from `render.yaml`.
- **A service created by hand** (*New* → *Web Service*) does not read `render.yaml`: add every variable listed there
  under *Environment* (`APP_SECURE_COOKIES`, `APP_DEV_MODE`, `DB_POOL_SIZE`, `APP_DEMO_RESTOCK` on a demo, ...) and set
  *Settings* → *Build & Deploy* → *Auto-Deploy* to **After CI Checks Pass**. Without `APP_SECURE_COOKIES=true` the
  login cookie lacks the `Secure` flag.
- **E-mail**: Render's free plan blocks outgoing SMTP ports (25, 465, 587), so verification codes use an HTTPS API.
  **Gmail API** (free, about 500 e-mails a day, good delivery because the mail really comes from Gmail): in Google
  Cloud create a project, enable the Gmail API, set up the OAuth consent screen (External) and publish it (*In
  production*, so the refresh token does not expire after 7 days), create an OAuth client of type *Web application*
  with the redirect URI `https://developers.google.com/oauthplayground`; in the OAuth 2.0 Playground use your own
  credentials, authorise the scope `https://www.googleapis.com/auth/gmail.send` with the site's Gmail and exchange the
  code for a refresh token. Set `GMAIL_CLIENT_ID`, `GMAIL_CLIENT_SECRET`, `GMAIL_REFRESH_TOKEN` and `MAIL_FROM`.
  **Brevo** is the alternative: a free account (it asks to verify a phone number), a verified sender under *Senders*
  and an API key with only *Transactional email* access, then `BREVO_API_KEY` and `MAIL_FROM`. Mail can still land
  in Spam; the verify page says so.
- **`DB_URL` for TiDB Cloud** (TLS with certificate and host-name verification; TiDB Cloud's certificate is signed
  by a public CA that the Java runtime already trusts, so no certificate file is needed):
  `jdbc:mysql://<host>:4000/sheshbazar?sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3&connectionTimeZone=UTC&characterEncoding=UTF-8`
- **Memory**: the image sizes the Java heap from the container limit (`-XX:MaxRAMPercentage=50`), so it fits a
  512 MB instance. Override with a `JAVA_OPTS` environment variable on larger plans.
- **HTTPS**: Render terminates TLS; Tomcat's `RemoteIpValve` (added in the Dockerfile) reads `X-Forwarded-Proto`.
  Keep `APP_SECURE_COOKIES=true`.
- **Deploys**: a push to `main` is deployed once its GitHub checks pass (`autoDeployTrigger: checksPass`). The
  [CI workflow](../.github/workflows/ci.yml) runs the unit tests against a throwaway MySQL 8 (including the JDBC test)
  and builds and starts the Docker image with `PORT` set and a 512 MB limit. Unit tests also run during Render's image
  build; that build has no database access, so the JDBC test skips itself there.
- **Free-plan behaviour**: the service sleeps after about 15 minutes without visitors and the next visit takes
  about a minute. Background jobs (expiry scan, hold release) pause while it sleeps and catch up when it wakes.
  Sessions are kept in memory, so a restart or redeploy signs everyone out.
- **Demo restock** (`APP_DEMO_RESTOCK=true`, set in `render.yaml`): demo food is close to expiry by design, so seeded
  deals end within hours or days. Every 10 minutes a background job lists again, for each verified shop, every active
  product (and Rescue Box title) whose listings have all expired and that has no open listing. It uses the normal
  seller relist / Rescue Box paths, so validation and food-safety caps apply; the new deal lives as long as the
  original (at least a day, at most a week, within the food-type cap). Nothing is deleted or changed: each restock adds
  a batch (`DEMO-<yyMMddHHmm>`) and a listing, and ended listings stay as history. Products the seller deactivated,
  removed listings are never used as templates, and a paused listing counts as open (no restock). To stop a product
  being restocked, the seller deactivates the product. The new deal gets the discount of the last ended deal of that
  product that had one, saved through the seller discount form (so it appears in the discount history). Each product
  waits its own fixed pause of up to 3 hours after its deal ends, so deals that ended together come back, and end
  again, at different times. The startup log says `Demo restock is ON` when it is enabled.
- **TiDB notes**: CHECK constraints are not enforced unless `tidb_enable_check_constraint` is on (the application
  validates the same rules); auto-increment ids are unique but may jump (e.g. 1, 2, 30001). Back up with `mysqldump`
  over TLS like any MySQL server.

## 6. Production security checklist

- [ ] `APP_DEV_MODE=false` and the startup log shows `devMode=false`.
- [ ] **Change every seed/demo password** (admin included) or do not load seed data at all. Seed passwords are known to developers and must never work on a public site.
- [ ] Production passwords and database credentials are kept outside the repository (password manager, environment variables). `.gitignore` already excludes `db.properties`, `.env`, `*.local.md`, keys and SQL backups.
- [ ] A dedicated database account with only `SELECT, INSERT, UPDATE, DELETE` on the application database (run migrations with a separate administrative account).
- [ ] HTTPS in front of Tomcat and `APP_SECURE_COOKIES=true`.
- [ ] Tomcat's `manager`, `host-manager`, `docs` and `examples` applications removed or locked down.
- [ ] The Demo Clock (admin menu) is meant for demonstrations; avoid using it on real data.
- [ ] Regular database backups (the database also holds shop and product photos).
