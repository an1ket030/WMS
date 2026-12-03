# Warehouse Management System — Interview Preparation Guide

This guide is a project-specific interview companion for the WMS backend in this repository. It covers what the application actually does, how to explain its design, likely technical and behavioral questions, and sensible next steps. Practice the ideas in your own words; do not memorize claims that you have not verified.

## 1. Project at a glance

**WMS** is a Java 17, Spring Boot REST API for a small multi-warehouse operation. It manages product and warehouse records, inventory quantities and reservations, immutable stock movement history, customer orders and their lifecycle, and user authentication/authorization. PostgreSQL is the source of truth; Flyway creates and seeds the schema.

The service is organized into controllers, services, repositories, domain entities, DTOs, mappers, security, and exception handling. Stock-changing operations and order transitions are transactional. Inventory rows have database constraints, optimistic version fields, and pessimistic locks for key existing-row operations. Order confirmation reserves stock; shipment deducts reserved stock. Changes and actors are recorded in stock movements.

It is a **backend API**; there is no browser UI. Swagger UI is available for API exploration. The planned phases 1–7 have implementation work in the repository. That does not mean every test has been run: the full suite and the newer PostgreSQL Testcontainers integration test still need a successful `mvn verify` in an environment with Maven, JDK 17, and a working Docker daemon.

### The problem it solves

Without a shared inventory service, warehouses can oversell the same stock, operators cannot easily find low-stock items, order fulfillment can leave inventory inconsistent, and audits may not show who changed stock. WMS centralizes those operations behind validated APIs, coordinates database writes, and keeps a movement trail.

### Scope

Included: user roles, products, warehouses, inventory receipt/adjustment/transfer/search/low-stock/history, customer orders, stock reservation and release, JWT authentication, validation, error responses, migrations, API docs, and tests.

Not included: a frontend, payment processing, supplier/purchase-order management, carrier integration, barcode scanning, multi-tenant isolation, refresh tokens, distributed messaging, or deployment orchestration. These are possible future extensions, not current features.

## 2. Interview introductions

### One-minute introduction

> I built a Warehouse Management System backend in Java 17 and Spring Boot 3. It exposes REST APIs for products, warehouses, inventory, and customer orders, with PostgreSQL and Flyway for persistence. The core business problem I focused on was keeping stock correct across warehouses and order fulfillment. Inventory changes run transactionally and create stock-movement audit records. Order confirmation reserves stock, cancellation can release it, and shipping deducts the reservation. The API uses JWT authentication, BCrypt password hashing, and ADMIN, MANAGER, and STAFF roles. I also added validation, consistent JSON errors, Swagger documentation, unit and controller tests, and a PostgreSQL Testcontainers integration flow. The project is backend-only; I’m especially interested in discussing the transaction and concurrency decisions.

### Five-minute introduction

> The project is a Warehouse Management System REST API for businesses that hold products in several warehouses and fulfill customer orders. The goal was to make inventory and order operations consistent and auditable rather than treating stock as a simple number that any endpoint can update.
>
> The code follows a layered Spring architecture. REST controllers accept and validate request DTOs, services hold business rules and transaction boundaries, Spring Data repositories access PostgreSQL, and manual mappers convert domain entities to response DTOs. Flyway owns the schema. The main domain objects are Product, Warehouse, InventoryItem, StockMovement, Order, OrderItem, and User. Inventory is unique per product and warehouse. An inventory item tracks on-hand and reserved quantities; available stock is derived as on-hand minus reserved.
>
> The most important workflow is order fulfillment. An order starts in CREATED. On confirmation, the service validates the state, locks the order and its inventory rows, checks availability, reserves each line, changes the order to CONFIRMED, and writes reservation movements in one transaction. It can then move to PICKING and SHIPPED; shipment deducts reserved and on-hand amounts and writes outbound movements. Confirmed orders can be cancelled and their reservation released. Invalid transitions fail with a business conflict. A failure while reserving one line rolls back the whole transaction, so earlier lines and their movements do not commit alone.
>
> For concurrency, InventoryItem has a JPA `@Version` field and the repository exposes pessimistic write locks for stock-changing paths. The order service locks line inventory in product-ID order to reduce deadlock risk when concurrent orders contain the same products in different order. PostgreSQL also enforces non-negative quantities and uniqueness. The code has to be careful around inventory rows that do not exist yet: a row lock cannot lock a missing row, so the unique key remains an important final guard and production code should add a deliberate retry or pre-created inventory strategy for that race.
>
> Authentication is stateless JWT. Login uses Spring Security’s authentication manager and BCrypt. The JWT filter verifies a bearer token and reloads the active user from the database for each request, so a deactivated user or changed role is reflected on the next request. Role rules separate warehouse/user administration, product and stock operations, and staff order fulfillment. The current user ID comes from the authenticated principal for audit entries, not from client-supplied JSON.
>
> The repository contains domain and service unit tests, MockMvc controller tests, security/JWT tests, and a Testcontainers integration test that starts PostgreSQL, verifies migrations and seed data, authenticates users, receives stock, and fulfills an order. JaCoCo is configured to report coverage. The integration test and full suite still need to be run with Maven and Docker available; I would present the test design as implemented, but I would not claim a current green full-suite run until I have the report. Swagger UI documents the API and bearer authentication. A multi-stage Dockerfile builds the API image; Docker Compose currently defines PostgreSQL.

> The key trade-off is that this project prioritizes understandable, database-backed correctness over distributed scale. It is a strong foundation for a small service, and I would next tighten concurrent creation of missing inventory rows, verify coverage, add broader failure-case integration tests, and then consider events, reporting, and deployment automation as real requirements emerge.

### Short version for a recruiter

> I built a Java/Spring Boot warehouse API with PostgreSQL, transactional inventory and order workflows, JWT role security, Flyway migrations, Swagger, and automated tests. I focused on stock correctness, auditability, and explaining the trade-offs in database concurrency.

## 3. Architecture

```mermaid
flowchart LR
    Client[API client or Swagger UI] --> Security[Spring Security filter chain]
    Security --> Controller[REST controllers]
    Controller --> DTO[Validated request DTOs]
    Controller --> Service[Application services]
    Service --> Domain[Domain entities and rules]
    Service --> Mapper[Manual DTO mappers]
    Service --> Repo[Spring Data JPA repositories]
    Repo --> DB[(PostgreSQL 15)]
    Flyway[Flyway migrations and seed data] --> DB
    Service --> Mapper --> Controller
    Errors[Controller advice and security handlers] -. maps failures .-> Client
    OpenAPI[Springdoc OpenAPI / Swagger UI] -. describes API .-> Client
```

### Request lifecycle

1. A client calls an `/api/v1/...` endpoint. For protected routes it supplies `Authorization: Bearer <JWT>`.
2. The Spring Security filter chain invokes the JWT filter. It parses and verifies the signed token, loads the current active user, and places that principal and its current role in the security context.
3. URL authorization checks the HTTP method, route, and role. Authentication failures become JSON 401 responses; authenticated users without permission receive JSON 403 responses.
4. The controller binds a request DTO and Bean Validation checks it. The controller passes the validated request and authenticated actor ID to a service.
5. The service applies business rules and the transaction boundary. It loads entities through repositories, invokes domain methods, and saves related records.
6. A mapper returns response DTOs. JPA commits the transaction; a failure rolls back the write set. `@RestControllerAdvice` maps application errors into the shared JSON error shape.

### Package responsibilities

| Area | Responsibility | Examples |
|---|---|---|
| `controller` | HTTP routes, binding, status codes, principal extraction | `OrderController`, `InventoryController` |
| `dto/request`, `dto/response` | Validated input and safe output contracts | `CreateOrderRequest`, `OrderResponse` |
| `service` | Use cases, transactions, business coordination | `OrderService`, `InventoryService` |
| `domain/entity`, `domain/enums` | Persistent domain state and invariant checks | `InventoryItem`, `OrderStatus` |
| `repository` | Persistence queries, paging, and lock declarations | `InventoryItemRepository` |
| `mapper` | Explicit entity/DTO conversion | `OrderMapper`, `UserMapper` |
| `security` | JWT, user principal, authentication, authorization | `JwtService`, `SecurityConfig` |
| `exception` | Consistent REST error conversion | `GlobalExceptionHandler` |
| `config` | Framework integration configuration | `JpaConfig`, `OpenApiConfig` |

### Data model / ER description

```mermaid
erDiagram
    USER ||--o{ ORDER : creates
    USER ||--o{ STOCK_MOVEMENT : performs
    WAREHOUSE ||--o{ INVENTORY_ITEM : stores
    PRODUCT ||--o{ INVENTORY_ITEM : stocked_as
    WAREHOUSE ||--o{ STOCK_MOVEMENT : records
    PRODUCT ||--o{ STOCK_MOVEMENT : records
    WAREHOUSE ||--o{ ORDER : fulfills
    ORDER ||--|{ ORDER_ITEM : contains
    PRODUCT ||--o{ ORDER_ITEM : ordered_as
```

An `InventoryItem` represents the quantity of exactly one product in exactly one warehouse; a database unique constraint protects `(product_id, warehouse_id)`. An `Order` belongs to a warehouse and a creating user and contains order items. Each order item snapshots `unitPriceAtOrderTime`, so later product price changes do not rewrite a past order total. `StockMovement` points to the product, warehouse, and user responsible for each stock event. It is intentionally an append-only record and has no mutable `updatedAt`.

## 4. Technology stack

| Technology | Use in this project |
|---|---|
| Java 17 | Records, modern language syntax, and application runtime target |
| Spring Boot 3.3.6 | Application bootstrap and dependency/configuration integration |
| Spring Web | REST controllers and JSON HTTP APIs |
| Spring Data JPA / Hibernate | Entity persistence, repositories, paging, specifications, and locks |
| Spring Security | Authentication manager, stateless authorization, password encoding |
| Jakarta Bean Validation | Request and query parameter validation |
| PostgreSQL 15 | Relational source of truth and constraints |
| Flyway | Versioned schema migration and local demo seed data |
| JJWT 0.12.6 | Signed JWT creation and verification |
| springdoc-openapi 2.6.0 | OpenAPI document and Swagger UI |
| JUnit 5, Mockito, Spring Boot Test | Domain, service, and controller test support |
| Testcontainers | Disposable real PostgreSQL for integration tests |
| JaCoCo 0.8.12 | Coverage instrumentation and HTML report during `mvn verify` |
| Docker Compose | Local PostgreSQL service |
| Docker multi-stage build | Java 17 build image and smaller Java 17 runtime image |

## 5. Core workflows to explain

### Inventory quantities

- `quantityOnHand`: physical quantity in the warehouse.
- `quantityReserved`: portion committed to confirmed orders.
- `availableQuantity = quantityOnHand - quantityReserved`.
- Reserve increases reserved only. Release decreases reserved only. Deduct decreases both on-hand and reserved. Receive increases on-hand. Adjustment changes on-hand but cannot reduce it below reserved stock.
- Transfers debit the source and credit the destination within the same transaction, with a negative `TRANSFER_OUT` movement and positive `TRANSFER_IN` movement.
- Low stock means `availableQuantity <= product.reorderLevel` for active products and warehouses.

### Order state machine

```text
CREATED ──confirm──> CONFIRMED ──pick──> PICKING ──ship──> SHIPPED ──deliver──> DELIVERED
   │                      │
   └──cancel──> CANCELLED└──cancel──> CANCELLED
```

`DELIVERED` and `CANCELLED` are terminal. The enum owns allowed transitions and rejects invalid edges. On `CONFIRMED`, each line reserves stock. A confirmed cancellation releases the reservation. Shipment deducts the reserved units. Every stock-affecting order transition writes movements in the same transaction as the inventory and order update.

### Authentication and roles

- `POST /api/v1/auth/login` authenticates credentials and returns a bearer token.
- `POST /api/v1/auth/register` makes the first account ADMIN; after an account exists, only an authenticated ADMIN can register additional users. The dev migration seeds `admin@wms.local` / `Admin@123`.
- Passwords use BCrypt; response DTOs do not include `passwordHash`.
- JWT is stateless and uses a configurable secret (`JWT_SECRET`) and expiration (`JWT_EXPIRATION_MS`). The code includes a development fallback; replace it in real environments.
- The filter reloads the user from PostgreSQL on each request. This costs a DB read but means deactivation and role changes apply without waiting for an old token to expire.
- Roles: ADMIN manages users and warehouses; MANAGER manages products and inventory and may perform all order transitions; STAFF may view, create orders, and pick/ship. Login and registration are public routes. Other API routes require authentication.

### API route map

Base path: `/api/v1`.

| Resource | Main operations |
|---|---|
| Auth | `POST /auth/register`, `POST /auth/login` |
| Users | `GET /users`, `GET /users/{id}`, `PATCH /users/{id}/role`, `PATCH /users/{id}/deactivate` |
| Products | `POST /products`, `GET /products`, `GET /products/{id}`, `PUT /products/{id}`, `DELETE /products/{id}` (soft delete) |
| Warehouses | `POST /warehouses`, `GET /warehouses`, `GET /warehouses/{id}`, `PUT /warehouses/{id}`, `GET /warehouses/{id}/inventory` |
| Inventory | `POST /inventory/receive`, `/adjust`, `/transfer`; `GET /inventory/search`, `/low-stock`, `/movements` |
| Orders | `POST /orders`, `GET /orders`, `GET /orders/{id}`, and POST transitions `/confirm`, `/pick`, `/ship`, `/deliver`, `/cancel` |

List/search endpoints use validated pagination where implemented. Page size is capped at 100 and sort fields are allow-listed to prevent arbitrary sort properties. Products can be filtered by name/category/active; orders by status/customer/date; inventory movements by product/warehouse/type/date. Warehouse listing itself currently returns a list rather than a page.

## 6. Technical interview questions and model answers

Use these as concise starting points. Interviewers often ask follow-ups; explain the reasoning and limitations rather than stopping at the definition.

### Project design and Java

**1. Walk me through the architecture.**
The controller handles HTTP and validation, the service orchestrates business rules and transactions, repositories isolate persistence, entities enforce domain invariants, and mappers produce DTOs. Security runs before controller dispatch, and a controller advice maps application exceptions to a consistent error response.

**2. Why separate request/response DTOs from JPA entities?**
Entities model persistence and relationships; HTTP contracts should be stable and deliberately shaped. DTOs allow request validation, prevent accidental writes to internal fields, avoid leaking password hashes or lazy relationships, and prevent clients from coupling to the table model.

**3. Why manual mappers instead of MapStruct?**
The project is small enough that explicit mapping is easy to follow and debug, with no code-generation step. If mappings become repetitive across a much larger model, MapStruct could reduce boilerplate while keeping compile-time mapping checks.

**4. Where does object-oriented design appear?**
`BaseEntity` centralizes identity and timestamps through inheritance. Entities encapsulate state and expose controlled methods such as `reserve`, `release`, `deduct`, and order transitions. `Order` composes `OrderItem` objects. Repository interfaces abstract persistence. I would not claim the project has a custom `StockOperation` strategy hierarchy; the brief suggested it as an example, but it was not implemented because the operation set is currently small and explicit service methods are clearer.

**5. Why put stock checks in `InventoryItem` instead of only the service?**
The entity owns invariants such as reserved quantity never exceeding available/on-hand stock. Any caller using the domain methods gets the same guard. The service still coordinates multiple entities, persistence, and transaction boundaries.

**6. What does `BaseEntity` provide?**
It is a mapped superclass with generated ID and Spring Data auditing fields `createdAt` and `updatedAt`. It avoids repeating common fields for entities that need both. `StockMovement` intentionally does not extend it because audit movements should not have a mutable `updatedAt`.

**7. Why use Java records for DTOs?**
Request and response DTOs are value carriers; records make them concise and immutable by default. Bean Validation annotations can be applied to record components. Mutable entities are still used where persistence lifecycle and domain transitions require them.

**8. Why have a service interface only when useful?**
Spring stereotypes and constructor injection are enough for a single implementation. An interface is useful when there are multiple implementations, a stable module boundary, or a meaningful substitution point; adding one automatically for each service would create ceremony without a practical benefit.

**9. How are product and order filters composed?**
The services build Spring Data JPA `Specification` predicates only for filters that are present, then apply a validated `Pageable`. Inventory search uses repository JPQL for joins and search behavior. Sort keys are allow-listed at the API boundary.

### Transactions, persistence, and concurrency

**10. Why is order confirmation transactional?**
It modifies the order, potentially several inventory rows, and several stock movements. They represent one business action. If any product has insufficient available stock, the runtime exception rolls the transaction back so no partial reservation or movement is committed.

**11. What happens when only one line in a multi-line order has enough stock?**
The service locks the relevant inventory rows, then reserves each line in the transaction. If a later reserve fails, the transaction rolls back prior entity updates and movement inserts. The externally visible result is all-or-nothing.

**12. How is a transfer atomic?**
Source outbound, target inbound, and the paired movement records occur in one `@Transactional` method. A failure to debit or credit causes the transaction to roll back both sides and their audit rows. The source and target warehouses must differ.

**13. What is optimistic locking and how is it represented here?**
`InventoryItem.version` is annotated `@Version`. Hibernate includes the version in updates and detects a stale write if another transaction committed first. The global handler maps optimistic-lock failures to HTTP 409 with a retry-oriented message.

**14. Why also use pessimistic locking?**
Stock updates are especially contention-sensitive. Repository queries use `PESSIMISTIC_WRITE` for existing inventory rows so concurrent operations serialize while they check and change quantities. The version remains a second integrity mechanism and protects updates outside those locked paths.

**15. How do you reduce deadlock risk?**
For order operations, inventory is loaded in product-ID order. For transfers, the two warehouse inventory rows are locked in warehouse-ID order. Consistent acquisition order lowers circular wait risk. It does not eliminate all deadlocks; database lock timeouts and transaction retries can be added as operational safeguards.

**16. Can a row lock protect a row that does not exist yet?**
No. The current code can construct a new inventory item when none exists. The database unique key on product/warehouse prevents two duplicate rows from being committed, but concurrent first-time creation may still result in one request failing. A production hardening step would pre-create inventory rows, use an upsert/lock strategy, or catch the unique conflict and retry the operation.

**17. What if two orders try to reserve the last unit?**
For an existing inventory row, the first transaction obtains the write lock, checks available stock and reserves it. The second waits, then sees the reduced available amount and fails with insufficient stock. Database constraints are a final protection, not a replacement for the business check.

**18. Why store `quantityReserved` separately?**
Reservation distinguishes physical stock from stock already committed to open orders. It lets the system promise stock without prematurely removing it from on-hand, then release it on cancellation or deduct it at shipment. Available stock is derived, avoiding a separately persisted value that could drift.

**19. Why store order-item price snapshots?**
An order is a historical commercial record. `unitPriceAtOrderTime` means a later catalog price change does not rewrite prior order totals. `OrderItem.getLineTotal()` multiplies that snapshot by quantity.

**20. How do database constraints complement Java validation?**
Bean Validation gives clients clear errors early. Domain checks enforce business invariants in application code. PostgreSQL uniqueness, foreign keys, check constraints, and not-null constraints protect persisted data even if another code path bypasses the API or two requests race.

**21. Why Flyway instead of relying on Hibernate schema generation?**
Flyway migrations are versioned, reviewable, repeatable across environments, and suitable for controlled changes to production data. Hibernate is configured to validate the schema rather than create it implicitly.

**22. What are useful indexes and are any redundant?**
The schema indexes SKU, order number, product/warehouse inventory, order status, and movement creation time to support lookup and filtering. The SKU, order number, and composite inventory unique constraints already create unique indexes in PostgreSQL; explicit indexes on the same columns may be redundant and should be checked against query plans before production. Indexes improve reads but increase write/storage cost.

### REST, validation, and errors

**23. How does the API avoid exposing persistence details?**
Controllers accept request records and return response records; mappers translate entities. Entities are not serialized directly. This also limits lazy-loading surprises and lets API fields evolve independently from table fields.

**24. Why use DELETE for a soft delete?**
The route expresses the client's intent to remove a product, but the service sets `active=false` so order and audit references remain meaningful. Reads and active-operation checks can exclude inactive records. If retention needs become more explicit, an archive endpoint or deleted timestamp could clarify semantics.

**25. How is pagination made safer?**
The API bounds `page` and `size`, caps page size at 100, and uses an allow-list for sort fields. That avoids unbounded responses and invalid/arbitrary property paths. A future API can standardize pagination envelopes across all resources.

**26. What does the error response contain?**
It includes timestamp, HTTP status, reason, message, request path, and field-level errors. Validation is 400, missing resources 404, conflicts such as duplicates/insufficient stock/invalid states 409, unauthenticated is 401, and forbidden is 403.

**27. Why return 401 versus 403?**
401 means a valid authentication is missing or invalid. 403 means the user is authenticated but lacks the role/permission for that action. The filter chain and the JSON entry-point/access-denied handlers enforce this distinction.

### Security

**28. Explain the login and JWT flow.**
The login service passes a username/password authentication token to Spring's `AuthenticationManager`. The DAO provider loads user details and checks the BCrypt password. If successful, `JwtService` signs a token with subject, roles, issued-at, and expiry. On later calls the bearer filter verifies signature/expiry, reloads the active user, and creates an authenticated Spring Security principal.

**29. Why reload the user on each request instead of trusting role claims?**
It means role changes and deactivation take effect on the next request without waiting for token expiry. The trade-off is a database read and dependence on the user store for protected requests. At scale, a carefully bounded cache can reduce load but must preserve revocation semantics.

**30. What does stateless mean here?**
The server does not create an HTTP session to remember authentication. The client sends a signed bearer token on each request. The security config disables form login, HTTP Basic, CSRF session behavior, and configures `SessionCreationPolicy.STATELESS`.

**31. Why disable CSRF?**
This API authenticates with a bearer token explicitly supplied in the Authorization header rather than a browser cookie automatically attached by the browser. If authentication moves to cookies, CSRF protection must be reconsidered.

**32. How are passwords stored?**
Registration hashes them with BCrypt via Spring's `PasswordEncoder`; login compares the submitted password using the DAO provider. A one-way adaptive hash is stored, never a reversible encrypted password. User response DTOs omit the hash.

**33. Where does the JWT secret live?**
It is read from `JWT_SECRET` with an explicitly development-only fallback in configuration. The service rejects secrets shorter than 32 bytes and nonpositive expiration. A real deployment must inject a private secret through a secret manager/environment configuration and rotate it deliberately.

**34. What is a security limitation you would improve?**
There is no refresh-token lifecycle, per-token revocation list, MFA, rate limiting, or brute-force lockout. The dev fallback secret and demo password are for local setup only. Production would add secret management, login throttling, audit events, HTTPS, and a planned token/session revocation strategy.

### Testing and operations

**35. What test layers are present?**
Domain tests exercise inventory and order rules. Service tests use JUnit/Mockito for business workflows. MockMvc tests check controller responses and security. JWT/auth tests cover token and login behavior. A Spring Boot/Testcontainers integration test runs against disposable PostgreSQL and verifies migrations, seeded data, authentication, inventory audit, and order fulfillment.

**36. What does Testcontainers add over H2?**
It tests against PostgreSQL itself, including PostgreSQL migrations, constraints, SQL behavior, and the production database engine instead of relying on an in-memory substitute with different semantics. The container is disposable and isolated for the test.

**37. What is JaCoCo configured to do?**
It instruments tests and generates an HTML report during Maven `verify`, at `target/site/jacoco/index.html`. The current POM does not enforce an 80% threshold. A report/threshold should be run and tuned after the full suite is green; do not claim a measured coverage percentage without that report.

**38. Have all tests passed?**
The honest answer for this checkout is: tests were added, and an earlier Phase 4 checkpoint had 20 passing tests, but the final complete suite has not been run. Maven was unavailable in the working environment and Docker could not access its daemon, so the PostgreSQL Testcontainers test and current full-suite status are unverified. I would run `mvn verify` with JDK 17, Maven, and Docker before making a green-build claim.

**39. What does Actuator provide?**
The app exposes health and info endpoints, with `/actuator/health` permitted for a basic liveness/readiness check. Details are restricted by configuration. Production monitoring would add metrics, tracing, structured log correlation, and careful endpoint exposure.

**40. What is in Docker support?**
Docker Compose runs PostgreSQL 15. The multi-stage Dockerfile builds the Maven app with a JDK 17 image and copies the packaged JAR into a Java 17 runtime image. Compose does not yet include the application service; the image requires DB environment configuration when run.

## 7. Situational and system-design questions

Use a simple structure: **context → goal → action → result → reflection**. Give the interviewer the decision and its trade-off, not just a list of classes.

### Scenario A: Two operators reserve the last unit at the same time

**Answer approach:** Explain that the reservation check and update are inside one transaction and the existing inventory row is locked for write. One transaction reserves first; the other waits and then observes lower availability. It fails without partially reserving its order. Mention the `@Version` and DB constraints as additional protection. Be candid that a missing inventory row cannot be pessimistically locked and first-row creation needs a retry/upsert/pre-seeding policy.

### Scenario B: A five-line order has stock for four lines but not the fifth

**Answer approach:** Reserve all lines in the same transaction. The exception on the insufficient line rolls back the preceding four updates and all movement inserts. Return a 409 conflict and preserve consistent state. A test should query quantities and movement counts before/after, not only assert the exception.

### Scenario C: A transfer debits the source but destination persistence fails

**Answer approach:** Source and destination quantity updates plus both movement rows share one transaction. The failure causes rollback of all database mutations. Add an integration test that injects/causes a destination failure and verifies source quantity and movements remain unchanged.

### Scenario D: An employee leaves while holding a JWT

**Answer approach:** The filter reloads the user and checks `isEnabled()` on each protected request, so deactivation blocks further use immediately. Trade-off is a DB lookup per request. If caching is introduced, invalidation and revocation delay must be designed.

### Scenario E: Product price changes after an order is placed

**Answer approach:** The order item retains `unitPriceAtOrderTime`, so existing totals remain historically accurate. New orders use the current product price.

### Scenario F: A transfer deadlocks with another concurrent operation

**Answer approach:** Lock in a deterministic order (warehouse ID for transfer; product ID order for order lines) to reduce deadlock probability. Add transaction timeout/metrics and bounded retry for known transient deadlock exceptions only when safe and idempotent. Do not blindly retry a non-idempotent write.

### Scenario G: A customer retries an order-create request after a timeout

**Answer approach:** The order number is unique and duplicate attempts return conflict. For a friendlier reliable API, add an idempotency key with a stored request/result and define its scope/expiry. A timeout does not tell the client whether the first transaction committed.

### Scenario H: PostgreSQL is unavailable

**Answer approach:** The service cannot guarantee inventory/order correctness without its source of truth, so it should fail safely instead of accepting stock writes into memory. Surface health status, log correlation IDs, alert on database errors, and use connection timeouts/backoff. Do not return a successful mutation when the transaction did not commit.

### Scenario I: A report query becomes slow as the movement table grows

**Answer approach:** Measure first using PostgreSQL `EXPLAIN (ANALYZE, BUFFERS)`, inspect filters/order/pagination, and add or adjust a composite index based on the actual query. Consider date-based partitioning or a read replica only after workload evidence. Keep movement history append-only and preserve audit semantics.

### Scenario J: The business wants warehouse capacity enforced

**Answer approach:** Clarify whether capacity means total on-hand units, volume/weight, or SKU-specific capacity. Define whether reservations count. Put the invariant in a transactional service/domain check and a database-backed strategy that handles concurrency. The current `capacity` field is stored but is not currently enforced against inventory; don't claim it is.

### Scenario K: You need import of a million products

**Answer approach:** Avoid one giant synchronous request/transaction. Validate a file asynchronously, batch inserts with bounded chunk transactions, report row-level failures, and make the import idempotent. Use staging tables or a job queue if operational visibility/retry is needed.

### Scenario L: The API is slow under read traffic

**Answer approach:** Inspect endpoint latency and query count, look for N+1 queries, use `EntityGraph`/fetch joins where appropriate, paginate, inspect indexes, and cache only stable read data. Do not cache available stock without an invalidation/consistency design.

## 8. HR and behavioral questions

Personal answers should be true. Use the suggested structure, then add a real example from your own work or learning process.

**1. Tell me about yourself.**
Connect your Java/backend learning or experience to the role, mention this project briefly, and finish with what kind of engineering problem you want to solve. Keep it under 90 seconds and avoid repeating the full project introduction.

**2. Why did you build this project?**
Talk about wanting to understand more than CRUD: relational modeling, transaction boundaries, stock consistency, concurrency, authentication, and tests. Tie it to the backend role you are applying for.

**3. What was the hardest technical challenge?**
A strong project-based example is all-or-nothing stock reservation across several order lines. Explain the failure mode, transaction/lock choice, deadlock considerations, tests, and one remaining edge case (creation of a missing inventory row).

**4. Tell me about a mistake or something you would change.**
Use a real example. A credible project reflection: I initially focused on the service rules, then recognized that the true concurrency behavior had to be validated against PostgreSQL. I added Testcontainers integration coverage; the next step is to run it in a Docker-enabled CI and verify the new-row race. Avoid implying that unrun tests passed.

**5. How do you handle a disagreement about design?**
Describe clarifying the requirement, stating the options and trade-offs, using a small experiment or evidence, documenting the decision, and revisiting it if production behavior differs. Use a genuine example from school/work/team experience if possible.

**6. How do you prioritize when requirements compete?**
Start with correctness and risk: stock integrity and authorization precede convenience features. Break work into testable slices, clarify acceptance criteria, and communicate trade-offs early.

**7. How do you respond to feedback?**
Give a concrete example of receiving a review comment, understanding the risk, changing the implementation, and checking that the change worked. If you do not have a team example, talk honestly about how you would request a concrete repro and verify the fix.

**8. What motivates you?**
Choose a real motivation—solving operational problems, understanding systems end-to-end, or improving reliability—and support it with a specific example. Keep it personal and non-generic.

**9. What is a weakness you are addressing?**
Choose a real, manageable skill gap and show what you do about it. For example, if true: “I am still building experience with production observability. I have started adding health checks and learning how to trace database latency, and I want to apply that in a production team.” Do not present a fake humblebrag.

**10. Why should we hire you?**
Connect the job description to demonstrated skills: Java/Spring REST design, PostgreSQL/JPA, transactional domain workflows, and a willingness to discuss limitations honestly. Avoid claiming production scale experience you do not have.

**11. Where do you want to grow?**
Mention a direction aligned to the role: reliable distributed systems, production PostgreSQL, cloud deployment, observability, or frontend integration. State a near-term learning goal and an example of how you act on it.

**12. What did you learn from building independently?**
Explain how you had to define contracts and acceptance checks yourself, track changes, and distinguish “code exists” from “behavior is verified.” Mention the value of external review and CI as the next way to improve confidence.

## 9. Future of the project

Discuss future work in priority order and connect each item to a risk or user need.

### First: confidence and correctness

1. Run the full `mvn verify` suite with JDK 17, Maven, and Docker; fix any failures and record the generated JaCoCo report. Add a CI workflow so it runs on each push.
2. Add integration cases for create-product, invalid/duplicate data, insufficient multi-line reservation rollback, confirmed cancellation, failed transfer rollback, role boundaries, pagination, and movement history.
3. Reproduce concurrent first-time inventory creation and implement a retry/upsert or pre-provisioned inventory model. Add a concurrency test.
4. Check query plans and remove redundant indexes that duplicate unique-key indexes. Add indexes only for measured access paths.
5. Clarify whether warehouse capacity is a business constraint and implement it if required.

### Next: operate the service

6. Add the WMS app as an optional Compose service, health checks, readiness handling, and a non-root container user. Externalize production configuration and secrets.
7. Add CI/CD, deployment environments, database backup/restore guidance, structured logs, metrics, traces, request correlation IDs, and alerts.
8. Add rate limiting/login lockout policy, token revocation or refresh-token strategy, secure secret rotation, and stronger admin bootstrap controls.
9. Add an idempotency key for order creation and carefully designed transient retry for safe operations.

### Later, when the product needs it

10. Add supplier and purchase-order workflows, returns, cycle counts, barcode scanning, and batch CSV imports.
11. Add reporting dashboards or a read-optimized reporting store. Keep reporting workloads from degrading transactional inventory queries.
12. Introduce outbox/event publishing for integrations (shipping, notifications, analytics) only when asynchronous decoupling is needed. An outbox can ensure a committed database change and its event are not separated by a process crash.
13. Add caching for relatively stable product/warehouse reads. Avoid caching available quantity unless invalidation and concurrency semantics are well-defined.
14. Build a frontend only if there is a user-facing workflow requirement. It can consume the existing REST API; it is not present now.

## 10. Resume-ready project summary

Pick only bullets that match your actual contribution and the code you can explain.

- Built a Java 17 / Spring Boot REST API for multi-warehouse product, inventory, order, and user workflows with PostgreSQL persistence and Flyway migrations.
- Implemented transactional stock receipt, adjustment, transfer, reservation, release, and shipment flows with movement-level audit records.
- Modeled order lifecycle transitions and guarded stock operations with domain invariants, optimistic versioning, pessimistic locking, deterministic lock ordering, and database constraints.
- Added stateless JWT authentication, BCrypt password hashing, ADMIN/MANAGER/STAFF authorization, request validation, and consistent API errors.
- Added service/domain/controller tests and a PostgreSQL Testcontainers integration scenario; configured JaCoCo and Swagger/OpenAPI documentation.

Do not add a coverage percentage, “all tests passing,” “production deployed,” or scale claims until you have current evidence.

## 11. Demo and interview walkthrough

Suggested 5–7 minute live demonstration:

1. Show the package structure and explain the controller → service → repository flow.
2. Open `InventoryItem` and point to `getAvailableQuantity`, `reserve`, `release`, and `deduct`.
3. Show `OrderStatus.allowedNextStatuses()` and explain why the enum rejects invalid transitions.
4. Show `OrderService.confirm`/`ship`: transaction, locks, stock mutation, movement insert, and response mapping.
5. Show the unique key/check constraints in Flyway, and explain how DB rules complement domain checks.
6. Show the JWT filter/security config and point out that audit actor IDs come from the principal.
7. Show the Testcontainers integration flow and the JaCoCo Maven configuration. Clearly state whether you have run them in the current environment.
8. Finish with one limitation you would address next, such as concurrent creation of missing inventory rows.

Typical local commands (PowerShell, from the repository root):

```powershell
docker compose up -d postgres
$env:SERVER_PORT = "8081"
mvn spring-boot:run
```

Login, then use the returned access token:

```powershell
$base = "http://localhost:8081/api/v1"
$loginBody = '{"email":"admin@wms.local","password":"Admin@123"}'
$login = Invoke-RestMethod -Method Post -Uri "$base/auth/login" -ContentType "application/json" -Body $loginBody
$headers = @{ Authorization = "Bearer $($login.accessToken)" }
Invoke-RestMethod -Method Get -Uri "$base/products" -Headers $headers
```

To run tests and generate coverage, ensure the `mvn` command uses JDK 17 and Docker Desktop is running, then run `mvn verify`. Check the Surefire reports under `target/surefire-reports` and JaCoCo at `target/site/jacoco/index.html`. Testcontainers is configured to disable the PostgreSQL integration test when Docker cannot be detected, so confirm that `PostgresWorkflowIntegrationTest` actually ran before treating the integration check as passed.

## 12. Final interview checklist

- Explain the business problem before listing technologies.
- Be able to draw the request path and the order/inventory ER relationships.
- Define on-hand, reserved, and available stock precisely.
- Explain transaction rollback with a multi-line order example.
- Distinguish optimistic version checks from pessimistic row locks.
- Know the order transition graph and the stock effect of each transition.
- Explain JWT signature/expiry, current-user reload, 401 vs 403, and BCrypt.
- Describe the test layers and verify the current test report instead of relying on memory.
- Be candid about the missing UI, absent deployment, unrun full test suite, and race around creating missing inventory rows.
- Finish with a prioritized improvement tied to correctness, observability, or a real business need.

## Conclusion

WMS is a backend portfolio project that demonstrates layered Spring design, relational modeling, transactional business workflows, security, and auditability. Its strongest interview story is how inventory correctness is connected to order state changes and database behavior. The best preparation is to explain those decisions clearly, know what is implemented versus planned, and run the complete suite before stating that all checks pass.
