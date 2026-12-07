# QuettaByteFood

Food-delivery web app (Java servlets + JSP + Apache Derby). Customers order from shops, shop owners
accept and prepare orders, drivers deliver them, admins oversee everything. Payment is cash on delivery.

## Run it (NetBeans + GlassFish)

1. Open the project in NetBeans, then **Clean and Build** (the old `build/` and `dist/` folders were removed on purpose).
2. Start Java DB and make sure the database `food_delivery_db` (user `app`, password `123`) exists.
   *New database?* Run `database/01_schema.sql`, then optionally `database/02_demo_data.sql`.
   *Existing database?* Leave it alone. The schema file is only for fresh installs.
3. Run the project. The site opens at `/` (landing page).

Demo accounts (only if you ran `02_demo_data.sql`), password `ChangeMe-2026!`:
`admin@`, `owner@`, `driver@`, `customer@` + `quettabyte.test`. Delete them before going live.

Database settings can be overridden without editing code: `-Dqbf.db.url=... -Dqbf.db.user=... -Dqbf.db.password=...`
or the environment variables `QBF_DB_URL`, `QBF_DB_USER`, `QBF_DB_PASSWORD`.

## Roles and what each can do

| Role | Pages | Can do |
|---|---|---|
| Customer | `/customer/*` | Browse open shops, cart (one shop per order), save addresses, place and cancel (while pending) orders, track progress |
| Shop owner | `/shop/dashboard`, `/shop/profile` | Accept / prepare / cancel orders; add, edit and remove menu items and stock; edit shop name, description and address; open or close the shop; edit own name, phone and password |
| Driver | `/driver/dashboard` | Claim deliveries, mark picked up and delivered; route map that goes you -> shop -> customer, plus "Open in Maps" |
| Admin | `/admin/*` | Overview, change order status, approve shops / open or close / assign owners, create driver and shop-owner accounts |

## Order flow

PENDING (customer places) -> CONFIRMED (shop accepts) -> PREPARING -> OUT_FOR_DELIVERY (driver picks up) -> DELIVERED.
Cancelling at any point before delivery puts the stock back. Cancelled orders cannot be reopened.

## Things you may want to adjust

* Delivery fee: `OrderDAO.DELIVERY_FEE` (currently R 0.00; checkout uses the same value).
* When an order is delivered the payment is set to `PAID` on a best-effort basis; if your `PAYMENTS`
  table only allows other status values, the order still completes and a warning is logged.

## Notifications and messages

* Customers, shop owners and drivers get in-app notifications (bell in the top bar) for new orders, acceptance,
  preparation, pickup, delivery, cancellation, driver assignment and new messages. Drivers are alerted when an
  accepted order still needs a driver.
* Every order has one shared chat for its customer, shop owner and assigned driver (`/messages`).
* The tables and the new map columns are created automatically the first time they are needed.

## Addresses and routes

Addresses now have a search box (type a street and pick a result) or "use my location"; the exact map position is saved
with the address and shop. Routes use the saved position, and fall back to looser address searches if there is none.
Search and routing use free OpenStreetMap services (Nominatim, OSRM); for heavy traffic switch to a paid provider.
The search is limited to South Africa (`data-country="za"` on the address search block).

## Scheduled drop-off

At checkout a customer can choose "As soon as possible" or pick a drop-off time at least 2 hours from now (up to 14 days
ahead; times use the server's clock and time zone). The chosen time is shown to the customer, the shop, the driver and
admins. It is stored in `ORDERS.SCHEDULED_FOR`, which the app adds automatically.

## Order status check constraint (error code 23513)

If an older database restricts `ORDERS.ORDER_STATUS` to a different list of values, accepting an order fails with
code 23513. The app now detects that constraint the first time a status changes, converts common legacy values
(ACCEPTED, COMPLETED, ...) and replaces it with one that allows PENDING, CONFIRMED, PREPARING, OUT_FOR_DELIVERY,
DELIVERED and CANCELLED. See the server log for "order status constraint" lines.

## If an action shows "database problem (code ...)"

The page no longer shows a 500; it shows the database error code and writes the full error to the GlassFish server log.
