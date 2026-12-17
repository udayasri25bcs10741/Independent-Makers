# Independent Makers Marketplace

Spring Boot backend for the Independent Makers Marketplace (Lab 02 + Final Project). It keeps the required Lab 02 seller/listing contract and extends it into a full marketplace with JWT auth, carts, transactional checkout, orders, and in-app notifications.

## Tech stack
- Java 17, Spring Boot 4.2 (Maven wrapper included)
- Spring Web, Spring Data JPA/Hibernate, Spring Security (JWT), Bean Validation
- PostgreSQL
- JUnit 5 + Mockito + Spring Boot integration tests (PostgreSQL in CI; H2 fallback for local verification)
- Swagger/OpenAPI (springdoc), Docker/Docker Compose, GitHub Actions

## Architecture (modular monolith)
Base package: `edu.sst.independentmakersmarketplace`

- `controller/` REST endpoints (DTO in/out only)
- `service/` business rules, ownership checks, transactions
- `repository/` Spring Data JPA repositories
- `entity/` JPA entities
- `dto/` request/response records
- `security/` JWT filter/service, security config, user details
- `config/` OpenAPI config
- `exception/` custom exceptions + `GlobalExceptionHandler`
- `enums` are modeled as Java enums in `entity/` (roles/statuses)

## Core entities & relationships
- `UserAccount` (SELLER/SHOPPER) � owns one `SellerProfile` (seller) and one `Cart` (shopper).
- `SellerProfile` � required Lab 02 entity; one-to-many `Product`; owned by a SELLER account.
- `Product` � required Lab 02 entity; belongs to one `SellerProfile`; status `DRAFT|PUBLISHED|ARCHIVED`; `stockQuantity`, `photoUrl`.
- `Cart` / `CartItem` � one cart per shopper; cart items reference a product + quantity (no stock reservation).
- `MarketplaceOrder` / `OrderItem` � one order per checkout, one seller per order; `OrderItem` stores product reference + purchased `productName`, `unitPrice`, `quantity`, `subtotal` (historical price preserved). Status `PLACED -> SHIPPED`; payment `PENDING|SUCCESS|FAILED`.
- `InboxNotification` � recipient + optional order + message + read flag.

## Lab 02 contract (preserved)
**SellerProfile** `/api/profiles` (SellerProfileController): `POST /api/profiles` create, `GET /api/profiles` findAll, `GET /api/profiles/{id}` findById, `PUT /api/profiles/{id}` replace, `PATCH /api/profiles/{id}` patch, `GET /api/profiles/search?tag=` searchByTag.

**Product/Listings** `/api/listings` (ProductController): `POST /api/listings` create, `GET /api/listings` findAll, `GET /api/listings/{id}` findById, `PUT /api/listings/{id}` replace, `PATCH /api/listings/{id}` patch, `GET /api/listings/search?tag=` searchByTag, `GET /api/listings/by-owner/{ownerId}` findByOwnerId.

Service methods kept as required: SellerProfileService `create, findAll, findById, replace, patch, searchByTag`; ProductService `create, findAll, findById, replace, patch, searchByTag, findByOwnerId`.

DTOs (exact names): `SellerProfileCreate/Replace/PatchRequest, SellerProfileResponse`, `ProductCreate/Replace/PatchRequest, ProductResponse`. Repositories: `SellerProfileRepository#findByEmailIgnoreCase, findDistinctByTag`; `ProductRepository#findDistinctByTag, findByOwner_Id` (case-insensitive complete-tag JPQL, owner existence checked).

HTTP codes: 201 create, 200 read/update, 400 invalid input, 404 missing, 409 duplicate email/conflict, 402 declined payment. Empty search => `[]`. PUT supplies and replaces the full editable state (including explicit JSON nulls). PATCH fields are all optional: an omitted field and an explicitly supplied JSON `null` are both treated as "not supplied", so the existing value is preserved. Supplied values are validated by the service layer without requiring unrelated fields; an invalid supplied value returns 400. To clear a field, use PUT with the complete replacement state.
Lab 02 compatibility: a listing can be created or replaced with only `name`, `description`, `categoryTags`, and `sellerId`. Omitted later-lab fields default on create to price `0.00`, stock `0`, photo `null`, and status `DRAFT`; PUT preserves already-stored later-lab values. Default listing and tag search are not status-filtered, so every Lab 02 record is discoverable. Profile/listing endpoints are callable without a JWT for Lab 02; unauthenticated writes use a shared demo seller account, while JWT-authenticated sellers keep their own identity and ownership checks.

## Marketplace API
- Auth: `POST /api/auth/register`, `POST /api/auth/login` (returns JWT bearer token). Roles: `SELLER`, `SHOPPER`.
- Profiles/Listings: Lab 02 endpoints above (callable with or without JWT; see Lab 02 compatibility). Filtered discovery supports `GET /api/listings?category=&minPrice=&maxPrice=` (published, non-archived). Authenticated sellers manage only their own profile/listings.
- Cart (SHOPPER, own cart only): `GET /api/cart`, `POST /api/cart/items`, `PUT|PATCH /api/cart/items/{itemId}`, `DELETE /api/cart/items/{itemId}`, `DELETE /api/cart`.
- Checkout: `POST /api/checkout` body `{ "paymentToken": "..." }` (simulated). One seller per checkout.
- Orders: `GET /api/orders` (mine), `GET /api/orders/{id}`, `GET /api/orders/{id}/tracking` (shopper), `GET /api/seller/orders` (seller), `PATCH /api/seller/orders/{id}/ship` (seller, PLACED->SHIPPED).
- Notifications: `GET /api/notifications`, `PATCH /api/notifications/{id}/read`.

## Business rules / security
- JWT auth (`Authorization: Bearer <token>`). Passwords BCrypt-hashed. Role + resource-ownership enforced in services (IDs in requests are not trusted for ownership).
- Default `GET /api/listings` and tag search show all Lab 02 records; filtered discovery (`?category=&minPrice=&maxPrice=`) shows published, non-archived products. Archived products stay in DB so order history remains valid.
- Adding to cart DOES NOT reserve stock. Cart quantities must be positive; only published products can be added.
- Checkout is transactional: locks shopper + cart + product rows (pessimistic, ordered), revalidates published status and stock, enforces single-seller cart, calculates total from current server-side prices, creates order + order items (original name/unit price), decrements stock, simulates payment, clears cart. Any failure rolls back (cart/stock unchanged, no partial order). Overselling prevented by row locks + transaction.
- Payment is simulated (`SimulatedPaymentService`): tokens `decline`/`declined-*` fail (402) and roll back; other non-empty tokens succeed. Never send real card data.
- Consistent JSON errors via `GlobalExceptionHandler` (`timestamp,status,error,message,path/fields`). No stack traces.

## Run locally
Prereqs: Java 17, PostgreSQL 16.

1. Create DB/user (or use docker). Example:
   ```sql
   create database independent_makers;
   create user makers with password 'makers';
   grant all privileges on database independent_makers to makers;
   ```
2. Configure env (see `.env.example`):
   ```sh
   export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/independent_makers
   export SPRING_DATASOURCE_USERNAME=makers
   export SPRING_DATASOURCE_PASSWORD=makers
   export APP_JWT_SECRET=$(openssl rand -base64 48)   # >= 256-bit
   ```
   (Windows PowerShell: `$env:APP_JWT_SECRET = [Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Max 256 })))`)
3. Run:
   ```sh
   ./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
   ```
Swagger UI: `http://localhost:8080/swagger-ui/index.html` (OpenAPI JSON `/v3/api-docs`). Use the "Authorize" button with `Bearer <token>`.

## Run with Docker
1. `cp .env.example .env` and set a real `APP_JWT_SECRET` (and `POSTGRES_PASSWORD`).
2. `docker compose up --build`
3. App at `http://localhost:8080`.

## Tests
Unit tests:
```sh
./mvnw test
```
Full suite (unit + integration, requires PostgreSQL running and env vars set):
```sh
docker compose up -d database
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/independent_makers
export SPRING_DATASOURCE_USERNAME=makers SPRING_DATASOURCE_PASSWORD=makers
export APP_JWT_SECRET=$(openssl rand -base64 48)
./mvnw verify
```
Integration tests cover: insufficient stock (cart/stock unchanged), declined payment (rolled back), one-seller-per-checkout, historical price snapshot, and the mandatory concurrency case (two shoppers, last unit => exactly one success, one failure, stock 0, one order).

Without Docker/PostgreSQL, the same suite can be verified against the bundled test-only H2 database:
```sh
./mvnw clean verify \
  -Dspring.datasource.url='jdbc:h2:mem:verify;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE' \
  -Dspring.datasource.driver-class-name=org.h2.Driver \
  -Dspring.datasource.username=sa -Dspring.datasource.password= \
  -Dapp.jwt.secret=bG9jYWwtdGVzdC1zZWNyZXQtdmFsdWUtMzItYnl0ZXMtbWluaW11bS1sZW5ndGg=
```
H2 is test-scope only; the application still uses PostgreSQL by default.
### Verification result (2026-12-17)
`./mvnw clean verify` with the H2 test overrides above passed: 12 unit tests and 8 integration tests (20 total, 0 failures/errors). Coverage includes Lab 02 CRUD, PUT full replacement, PATCH partial updates with omitted/explicit-null fields, complete-tag case-insensitive search, owner lookup, documented error statuses, and the final-project checkout concurrency cases.

## Postman
Import `postman/Independent-Makers-Marketplace.postman_collection.json`. Set `baseUrl` (default `http://localhost:8080`). The collection stores `sellerToken`, `shopperToken`, `sellerId`, `productId`, `orderId` automatically and demonstrates the end-to-end flow.

## Notes
- `ddl-auto` is `update` for easy local/dev use; for production prefer Flyway migrations.
- Do not commit real secrets (`.env` is gitignored; `.env.example` is provided).
