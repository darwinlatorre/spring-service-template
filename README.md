# Spring Boot Service Template

Spring Boot 4.2 / Java 27 backend template organized by business capability
(screaming architecture), with hexagonal layers and one vertical slice per
operation. It ships a complete `products` capability as the working example
and an OIDC backend-for-frontend (BFF) for a single-page application.

## Using this template

1. Create a repository from it: *Use this template* on GitHub, or
   `gh repo create my-service --template <owner>/<template-repo> --private --clone`.
2. Rename the project, then delete the script and commit:
   `./rename.sh com.acme orders-service`. It changes the Maven coordinates,
   the Java package, the application name, and the local Keycloak realm and
   client. Update this README's title and introduction by hand.
3. Copy `.env.example` to `.env` and fill in the values.
4. Start PostgreSQL with `docker compose up -d` (port `5434`, database `dev`,
   credentials from `.env`).
5. Create the Keycloak realm and client described in
   [Configuration profiles](#configuration-profiles).
6. Run `set -a; . ./.env; set +a` and then
   `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`.

`products` is the reference capability: it shows every layer, the REST
contract, error mapping, persistence, migrations, and logging. Copy its shape
for each new capability. To start without it, delete the `products` packages
and tests, migrations `V1` to `V4`, and the product sections of this README;
`shared` and `identity` do not depend on it.

GitHub Actions runs `./mvnw verify` against PostgreSQL on every push to
`main` and on pull requests (`.github/workflows/ci.yml`).

## Java formatting

Spotless formats Java source and tests, sorts imports, and uses
`.mvn/eclipse-formatter.xml` to put one record component per line, one
annotation per line, and preserve line breaks in multiline builder chains.
Wrapped method calls and annotations put one argument per line, with the
closing parenthesis on its own line. Short calls and annotations may stay
on one line.
Imports are grouped in this order, with one blank line between groups:
`java`, `javax` and `jakarta` together, other imports, Spring Framework,
then static imports.
Maven runs `spotless:check` during `validate`, so `./mvnw clean verify` fails
before compilation if formatting is off. The build never rewrites source
files. Run `./mvnw spotless:apply` to fix formatting locally or
`./mvnw spotless:check` to check it directly. Maven fetches the tools on first
use.

With the Maven cache populated, run `sh src/test/scripts/spotless-gate.sh`
to verify import group order and that unformatted Java fails before compilation.
Run `sh src/test/scripts/spotless-annotation-wrap.sh` to verify annotation wrapping.

## Logging

| Profile | Output | Log levels |
| --- | --- | --- |
| `dev` | Human-readable lines on stdout | Application `DEBUG`, root `INFO` |
| `prod`, or no profile | One ECS JSON object per event on stdout | Root `INFO` |

Production JSON includes the timestamp, service, logger, level, and message.
Set `APP_ENVIRONMENT` to label a deployment (default: `production`). A collector
can forward stdout to Grafana Loki or Elasticsearch; no collector is installed.

The application does not emit a custom log for every HTTP request or add a
request ID header. Use access logs at the server or proxy if you need request
statuses and timings. Both console formats can include MDC values supplied by
application code or future tracing instrumentation.

Both formats use a bounded async queue of 2,048 events. A full queue applies
backpressure instead of discarding events while the app is running. Graceful
shutdown allows up to five seconds for the queue to flush.

### Product events

| ECS `event.action` | Level | Fields |
| --- | --- | --- |
| `product.created` | INFO | `productId` |
| `product.updated` | INFO | `productId` |
| `product.deleted` | INFO | `productId` |
| `product.fetched` | DEBUG | `productId` |
| `product.listed` | DEBUG | `page`, `resultCount` |

Write events are emitted after commit, including soft deletion. A rollback
does not emit a success event. Read events stay off at the default production
log level. They do not repeat not-found errors or include search filters.

Any collector that reads stdout can parse the ECS JSON and use the stable
`event.action` field. For example, increment a counter per write action and
keep `productId` out of metric labels. No collector, backend, Micrometer, or
metrics endpoint is configured. Log-derived counters are not an audit record.

### Production log rotation

The app does not write log files. Configure retention in the runtime that
collects stdout. For example, in Docker Compose, give the service a bounded
`local` logging driver:

```yaml
logging:
  driver: local
  options:
    max-size: 20m
    max-file: "5"
```

## Products

The `products` feature defines `Product` in `domain/model` and its validation
exception in `domain/exception`. `Product.create()` generates an ID for a new
product. Use the constructor or builder to supply an existing ID. All three
paths validate ID, SKU, name, and price in that order. State changes only
through `rename()` and `changePrice()`, which validate before changing the
product. There are no public setters, and no empty constructor is exposed;
the ID and SKU never change.

The application layer separates commands from queries. Each operation has an
inbound port in `application/port/in`:

| Operation | Handler | Input |
| --- | --- | --- |
| Create | `command/create/CreateProductHandler` | `CreateProductCommand` |
| Update | `command/update/UpdateProductHandler` | `UpdateProductCommand` |
| Delete | `command/delete/DeleteProductHandler` | Product UUID |
| Get | `query/get/GetProductHandler` | Product UUID |
| List | `query/list/ListProductsHandler` | `ListProductsQuery` |

Each handler implements only its own port. Commands and queries still share
the same outbound `ProductRepositoryPort` and database. Creation inserts
the validated domain product and returns only its UUID. Updating remains
transactional.

Within `products`, `infrastructure/adapter/in/rest/dto/req` contains
`CreateProductReq`, and `dto/res` contains `CreateProductRes`, which exposes
only the UUID. The request declares Bean Validation constraints for SKU
(nonblank, up to 64 characters), name (nonblank, up to 200), and price
(required, nonnegative, up to 10 integer and 2 fractional digits).
`ProductController`, next to `dto/`, validates incoming requests and
delegates to the corresponding inbound port.
Send `API-Version: 1` to select version 1. Requests without the header
default to version 1 for backward compatibility. Unsupported versions
return `400 Bad Request`.

### OpenAPI and Swagger UI

Run the application with the `dev` profile and open
[`/swagger-ui.html`](http://localhost:8080/swagger-ui.html). The OpenAPI
definition is available as [JSON](http://localhost:8080/v3/api-docs)
and [YAML](http://localhost:8080/v3/api-docs.yaml).

The specification describes the five product operations, the default API
version, list filters and pagination, the `Location` header on creation,
and common error statuses.
The documentation is disabled by default and enabled in `dev`.
The documentation paths are public, but API calls from Swagger UI need a
signed-in session: open `/oauth2/authorization/oidc` first, sign in, and return
to Swagger UI. In `dev`, Swagger UI sends the CSRF header for write requests.

### Authentication

The application is the backend for frontend (BFF) of the Angular SPA. An
external OIDC provider (Keycloak, Auth0, or any other) authenticates the user;
this application runs the Authorization Code flow as a confidential client and
keeps the tokens in the server session. The browser never receives a token:
it only holds the session cookie (`HttpOnly`, `Secure`, `SameSite=Lax`) and the
`XSRF-TOKEN` cookie.

| Step | Request | Response |
| --- | --- | --- |
| Who is signed in | `GET /api/me` | `200 OK` with `id`, `username`, `email`, and `name` (`null` when the provider does not send the claim), or `401 Unauthorized`. |
| Sign in | Navigate (not XHR) to `/oauth2/authorization/oidc` | Redirect to the provider, then back to `/` with a session. |
| Call the API | Any `/api/**` request with the session cookie | Normal response, or `401` without a redirect when there is no session. |
| Write | `POST`, `PUT`, `DELETE` with header `X-XSRF-TOKEN` equal to the `XSRF-TOKEN` cookie | `403 Forbidden` when the header is missing or wrong. |
| Sign out | XHR `POST /logout` with `X-XSRF-TOKEN` | `202 Accepted` with the provider's end-session URL in `Location`; navigate to it to end the provider session. |

Angular's `HttpClient` already echoes `XSRF-TOKEN` as `X-XSRF-TOKEN` for
same-origin writes. Signing in rotates the CSRF token and the new
`XSRF-TOKEN` cookie arrives with the next response, so the SPA should call
`GET /api/me` after the login redirect and before its first write. The SPA and this application must be served from the same
origin, for example behind a reverse proxy, or with the Angular dev server
proxying `/api`, `/oauth2`, `/login`, and `/logout` to port `8080`.

Authentication is required, but no role or scope rules are enforced yet: any
user the provider signs in can call every endpoint. Provider claims are read
only in `OidcUserAdapter`; the rest of the application uses
`User`.

Sessions are stored in PostgreSQL with Spring Session JDBC (tables
`spring_session` and `spring_session_attributes`, created by migration `V5`),
so they survive restarts and deployments and work across several instances.
The session cookie is named `SESSION` and expires after 30 minutes without
activity. Spring Session stores attributes with Java serialization: after a
Spring Security upgrade, run `DELETE FROM spring_session;` to sign everyone
out instead of failing on old sessions.

### Health checks

`GET /health` returns `{"status":"UP"}`, or `503` with `DOWN`, without a
session. It includes the database check but never shows component details.
`GET /health/liveness` and `GET /health/readiness` serve container probes.
Spring Boot Actuator provides them, but no other management endpoint is
exposed and there is no `/actuator` path.

### Endpoint reference

| Endpoint | Response |
| --- | --- |
| `POST /api/products` | `201 Created`, an absolute `Location` without query parameters, and `{"id":"…"}`; `409 Conflict` if the SKU is already reserved. |
| `GET /api/products/{id}` | `200 OK` with `id`, `sku`, `name`, and `price`, or `404 Not Found`. |
| `GET /api/products?page=0&size=20` | `200 OK` with `{"items":[…],"page":0,"size":20,"hasNext":false}`: the active products on that page ordered by SKU, the requested position, and whether another page follows. Page numbering starts at zero; size is 1–100. Optional filters: exact `sku`, case-insensitive substring `name`, and inclusive `minPrice` / `maxPrice`. An empty page returns `"items":[]`. No total is computed. |
| `PUT /api/products/{id}` | Replaces name and price without changing the SKU; `204 No Content`, `404 Not Found`, or `409 Conflict` with `code: PRODUCT_CONCURRENT_UPDATE` when a concurrent update to the same product wins; retry the request. Both fields are required. |
| `DELETE /api/products/{id}` | Marks the product as deleted; `204 No Content` or `404 Not Found`. |

Invalid requests return `400 Bad Request` without calling the use case.
List filters are combined before pagination. An inverted price range
(`minPrice` greater than `maxPrice`) returns `400 Bad Request`.

`GlobalExceptionHandler` delegates standard HTTP errors to Spring MVC's
`ResponseEntityExceptionHandler`, which returns RFC 9457 (`application/problem+json`).
DTO validation and field binding errors return `400` with Spring MVC's
default problem details and the application code `VALIDATION_ERROR`.
`ValidationErrorMapper` maps each violation to a
`ValidationErrorRes` in the `errors` array, with `field` and `message`
(`field` is `null` for object-level errors).
Field binding errors use a generic message in `errors`. A separate MVC type
mismatch, such as an invalid UUID path variable, can include the rejected
value in the standard `detail` field.

Business errors are mapped by context. The products REST
`ProductExceptionHandler` returns `404 Not Found` with `code: PRODUCT_NOT_FOUND`
for missing or deleted products. The corresponding application handler raises
`ProductNotFoundException` for lookup, update, and delete; the controller
does not decide whether the product exists. The handler also returns `409 Conflict` with
`code: DUPLICATE_PRODUCT_SKU` for an existing SKU (including a deleted product's
SKU). A SKU should be unique within its catalog. In this example, the client
supplies it and the database enforces uniqueness at insert time, even when
requests race. The adapter's explicit translation illustrates how to surface a
correctable conflict: only a duplicate SKU becomes `DuplicateProductSkuException`.
Other failures, such as a duplicate server-generated ID, are not reported as
SKU conflicts.
These responses keep the default HTTP titles and do not expose persistence details.

| Status | `code` | Cause |
| --- | --- | --- |
| `400` | `VALIDATION_ERROR` | Invalid body, query, or field binding; also a domain rule the request validation did not catch, with the same `errors` array |
| `404` | `PRODUCT_NOT_FOUND` | Missing or deleted product |
| `409` | `DUPLICATE_PRODUCT_SKU` | The SKU is already reserved |
| `409` | `PRODUCT_CONCURRENT_UPDATE` | Another request changed the product first (optimistic locking) |
| `500` | `INTERNAL_ERROR` | Unexpected failure; the detail is generic and the exception is logged |

Codes are declared in `CommonErrorCode` (shared) and `ProductErrorCode`
(products). Feature advice runs before `GlobalExceptionHandler`, whose
catch-all handler leaves Spring Security's `401` and `403` untouched.

Lookup returns a `ProductResult`; zero-based paginated listing returns a
`PageResult<ProductResult>` (`shared/application/query/result`), which the
controller converts to `PageRes`.
`ProductRepositoryPort` provides the corresponding persistence operations.
Deleted products are hidden from lookup and listing, cannot be updated,
and keep their reserved SKU. Update and delete return `false` when no
active product matches the ID.
`infrastructure/adapter/out/persistence` contains
`ProductJpaEntity`, which maps to the `products` table and uses the UUID
assigned by the domain. Hibernate assigns `createdAt` on insert with
`@CreationTimestamp`; JPA updates do not write that column. Existing rows
get the migration timestamp, not their original
creation time. `ProductPersistenceMapper` converts between `Product` and
`ProductJpaEntity`, preserving the ID and leaving `createdAt` to persistence.
The adapter injects the mapper and `ProductJpaRepository`, the Spring Data
repository for `ProductJpaEntity`. The entity implements `Persistable<UUID>`:
`isNew()` checks whether its `Long` version is null, even when its UUID is
already assigned.
Hibernate manages the `version` column for optimistic locking. A stale update
fails rather than overwriting a more recent change. Initial versions for
existing rows are set by the migration; the version is not set by the mapper.
Both mapping methods return `null` for a `null` source.
The persistence integration tests roll back their writes, except the
optimistic-lock test that commits in separate transactions and deletes its
test row afterward.

### Configuration profiles

| File | Profile | Purpose |
| --- | --- | --- |
| `application.yml` | always loaded | Shared settings: JPA, Flyway migrations at startup, API versioning, OIDC client, secure session cookie, ECS logging. Documentation off. |
| `application-dev.yml` | `dev` | Your machine: PostgreSQL at `127.0.0.1:5434/dev` (`docker compose up -d`), local Keycloak defaults, application `DEBUG`, Swagger UI on, session cookie without `Secure` (Safari over `http://localhost`). |
| `application-prod.yml` | `prod` | Deployed environment: database from the environment. |

| Variable | `dev` | `prod` |
| --- | --- | --- |
| `DB_URL` | — | Required |
| `DB_USERNAME`, `DB_PASSWORD` | Required | Required |
| `OIDC_ISSUER_URI` | Default `http://localhost:8081/realms/service-template` | Required |
| `OIDC_CLIENT_ID` | Default `service-template` | Required |
| `OIDC_CLIENT_SECRET` | Required | Required |
| `APP_ENVIRONMENT` | — | Optional log label, default `production` |

For `dev`, configure a confidential Keycloak client named `service-template` in the
realm `service-template` (port `8081`) with Standard Flow enabled, the redirect URI
`http://localhost:8080/login/oauth2/code/oidc`, and `http://localhost:8080` as
a valid post-logout redirect URI.

Do not store credentials in source control. Copy `.env.example` to `.env`
(ignored by Git), fill in the values, and export them before running, for
example with `set -a; . ./.env; set +a`. Run locally with
`./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`; deployments set
`SPRING_PROFILES_ACTIVE=prod`.

Flyway applies the migrations in `db/migration` at startup in every profile,
including the tests that start the application context. Run `./mvnw test`
against a dedicated PostgreSQL test database: point `SPRING_DATASOURCE_URL`,
`SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` at it.
