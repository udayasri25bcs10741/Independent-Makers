# Independent Makers Marketplace

A Spring Boot REST API for independent sellers and shoppers. The first two resources follow the supplied Lab 02 contract: `SellerProfile` and `Product`, with DTO-based create, list, retrieve, replace, patch, tag search, and owner listing operations. The later marketplace layer adds JWT accounts, seller and shopper roles, carts, one-seller checkout, simulated payments, order tracking, and notifications.

## Technology

- Java 17 and Spring Boot 4.2.0
- Spring MVC, Spring Data JPA, Spring Security, Bean Validation
- PostgreSQL
- Maven (`./mvnw` or `mvnw.cmd`)
- JUnit 5, Mockito, and Testcontainers for PostgreSQL integration tests
- Springdoc OpenAPI / Swagger UI

## Run with Docker

1. Copy `.env.example` to `.env` and replace the local passwords and JWT key. `APP_JWT_SECRET` must be a Base64-encoded key of at least 256 bits. Keep `.env` private; it is ignored by Git.
2. Start the database and API:

   ```sh
   docker compose up --build
   ```

3. Open `http://localhost:8080/swagger-ui/index.html` for interactive API documentation. OpenAPI JSON is at `/v3/api-docs`.

The compose file defaults are for local development only. Set `APP_JWT_SECRET` and `POSTGRES_PASSWORD` to private values before exposing the service.

## Run without Docker

Install Java 17 and PostgreSQL 16, create a database named `independent_makers`, and configure:

```text
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/independent_makers
SPRING_DATASOURCE_USERNAME=makers
SPRING_DATASOURCE_PASSWORD=your-local-password
APP_JWT_SECRET=your-base64-encoded-32-byte-or-longer-key
```

Then run:

```sh
./mvnw spring-boot:run
```

On Windows PowerShell use `.\mvnw.cmd spring-boot:run`.

## Authentication

Register a shopper or seller with `POST /api/auth/register`, then sign in with `POST /api/auth/login`. Both return a bearer token. Send it as `Authorization: Bearer <accessToken>` for protected calls. A seller creates their shop profile through `POST /api/profiles` after registration. A shopper can browse listings without signing in.

A seller can manage only their own profile and listings. Shoppers can manage only their own cart, orders, and notifications. Sellers can view and advance the fulfillment status of their own orders.

## Lab 02 API

All writes accept request DTOs; responses contain DTOs rather than JPA entities. A `PATCH` ignores fields that are absent or `null`; use `PUT` to explicitly replace every editable field. Tags match complete values without case sensitivity.

| Resource | Method and path | Java method |
| --- | --- | --- |
| Seller profiles | `POST /api/profiles` | `create` |
| Seller profiles | `GET /api/profiles` | `findAll` |
| Seller profiles | `GET /api/profiles/{id}` | `findById` |
| Seller profiles | `PUT /api/profiles/{id}` | `replace` |
| Seller profiles | `PATCH /api/profiles/{id}` | `patch` |
| Seller profiles | `GET /api/profiles/search?tag=ceramics` | `searchByTag` |
| Listings | `POST /api/listings` | `create` |
| Listings | `GET /api/listings` | `findAll` |
| Listings | `GET /api/listings/{id}` | `findById` |
| Listings | `PUT /api/listings/{id}` | `replace` |
| Listings | `PATCH /api/listings/{id}` | `patch` |
| Listings | `GET /api/listings/search?tag=drinkware` | `searchByTag` |
| Listings | `GET /api/listings/by-owner/{ownerId}` | `findByOwnerId` |

Create returns `201`. Reads and updates return `200`. Validation errors return `400`, missing resources `404`, duplicate contact emails or insufficient stock `409`, and declined simulated payments `402`.

## Marketplace API

- `POST /api/auth/register`, `POST /api/auth/login`
- `GET /api/cart`, `POST /api/cart/items`, `PATCH /api/cart/items/{productId}`, `DELETE /api/cart/items/{productId}`
- `POST /api/checkout`
- `GET /api/orders`, `GET /api/orders/{id}`, `PATCH /api/orders/{id}/status`
- `GET /api/notifications`, `PATCH /api/notifications/{id}/read`

The payment adapter is deliberately local and simulated. Tokens `decline` and `declined-*` simulate rejection; any other non-empty token simulates approval. Do not send real card or bank details. Checkout accepts one seller per cart. A failed or declined checkout rolls back the whole transaction and keeps the cart. Product rows are locked in ID order during checkout so competing purchases cannot oversell stock. Each order item stores a product ID reference, original name, original unit price, and purchased quantity, so catalog changes do not rewrite order history.

## Tests

Run `./mvnw test` for unit tests and `./mvnw verify` for the full build. PostgreSQL integration tests use Testcontainers and are skipped when Docker is unavailable. They cover insufficient stock, cart preservation, and two shoppers racing for the final item.

The GitHub Actions workflow runs `./mvnw -B verify` on pushes and pull requests to `main`; its integration tests start PostgreSQL with Testcontainers.

## Postman

Import `postman/Independent-Makers-Marketplace.postman_collection.json`. Set `baseUrl` to `http://localhost:8080`. Registration and login requests save separate `sellerToken` and `shopperToken` values; use the `Seller` and `Shopper` request folders with their matching accounts and role tokens.
