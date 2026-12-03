# Warehouse Management System (WMS)

A Java 17 and Spring Boot REST API for managing products, warehouses, inventory, and customer orders. The project is being built in phases as a readable example of layered backend design, domain rules, transactions, validation, and testing.

## Current status

- **Phase 1 complete:** Maven/Spring Boot foundation, PostgreSQL configuration, Docker Compose, domain entities and enums, initial Flyway schema, and core domain validation.
- **Phase 2 complete:** Spring Data repositories, seed data for a demo admin, three warehouses and five products, and duplicate product checks in orders.
- **Phase 3 complete:** Product and warehouse REST APIs, DTO validation and mapping, service behavior, consistent API errors, and focused service/controller tests.
- Later phases will add inventory operations, order workflows, JWT access control, and broader integration/documentation work.

## Technology

- Java 17, Spring Boot 3, Maven
- Spring Web, Spring Data JPA, Bean Validation, Spring Security, Actuator
- PostgreSQL 15 and Flyway
- JUnit 5, Mockito, Spring Boot Test, MockMvc, and Testcontainers dependencies
- springdoc-openapi / Swagger UI

## Phase 3 API

All API routes use `/api/v1` and return response DTOs.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/products` | Create a product |
| `GET` | `/products/{id}` | Get a product |
| `GET` | `/products` | Paginated product list; optional `name`, `category`, `active`, `page`, `size`, `sortBy`, and `direction` |
| `PUT` | `/products/{id}` | Update product details |
| `DELETE` | `/products/{id}` | Soft-delete (deactivate) a product; returns `204` |
| `POST` | `/warehouses` | Create a warehouse |
| `GET` | `/warehouses` | List warehouses ordered by code |
| `GET` | `/warehouses/{id}` | Get a warehouse |
| `PUT` | `/warehouses/{id}` | Update warehouse details |
| `GET` | `/warehouses/{id}/inventory` | Paginated inventory for a warehouse |

Pagination defaults to page `0` and size `20`; size is limited to `100`. Product listing defaults to sorting by name ascending. Warehouse inventory defaults to `updatedAt` descending. Invalid pagination, sort fields, sort directions, and request bodies return a structured `400` error. Missing resources return `404`; duplicate resources return `409`.

## Run locally

Requirements: JDK 17, Maven 3.8+, and Docker Desktop with Docker Compose.

From the repository root in PowerShell:

```powershell
docker compose up -d postgres
mvn spring-boot:run
```

The `dev` profile is active by default. PostgreSQL runs on `localhost:5432`; the default local database is `wms_db` with user `wms_user` and password `wms_password`. Override these with `DB_NAME`, `DB_USER`, `DB_PASSWORD`, and `DB_PORT` environment variables if needed. Flyway creates the schema and inserts demo records on first startup. The API listens on `http://localhost:8080`.

Stop the API with `Ctrl+C`, then stop PostgreSQL with:

```powershell
docker compose down
```

## Manual Phase 3 verification

Run the application and leave it running in one terminal. Use a second PowerShell terminal for the requests below. The current development security configuration permits requests without a token for local phase testing; JWT and role rules are planned for Phase 6.

### 1. Create a product

```powershell
$product = curl.exe -s -X POST http://localhost:8080/api/v1/products `
  -H "Content-Type: application/json" `
  -d '{"sku":"SKU-MANUAL-001","name":"Manual Test Widget","description":"Phase 3 check","category":"Testing","unitPrice":19.95,"reorderLevel":4}' | ConvertFrom-Json
$product
$productId = $product.id
```

Expect HTTP `201 Created`, a product response DTO, and an `id`. Repeating the create with the same SKU should return `409 Conflict`.

### 2. Read, filter, update, and soft-delete the product

```powershell
curl.exe -i "http://localhost:8080/api/v1/products/$productId"
curl.exe -i "http://localhost:8080/api/v1/products?name=Manual&category=Testing&active=true&page=0&size=10&sortBy=name&direction=asc"
curl.exe -i -X PUT "http://localhost:8080/api/v1/products/$productId" `
  -H "Content-Type: application/json" `
  -d '{"name":"Updated Manual Widget","description":"Updated in Phase 3 check","category":"Testing","unitPrice":21.50,"reorderLevel":5}'
curl.exe -i -X DELETE "http://localhost:8080/api/v1/products/$productId"
curl.exe -i "http://localhost:8080/api/v1/products/$productId"
```

Expect `200 OK` for reads and update, and `204 No Content` for delete. After delete, the final GET should still return the product with `active: false`, demonstrating soft deletion.

### 3. Check validation and not-found errors

```powershell
curl.exe -i -X POST http://localhost:8080/api/v1/products `
  -H "Content-Type: application/json" `
  -d '{"sku":"","name":"","category":"","unitPrice":0,"reorderLevel":-1}'
curl.exe -i http://localhost:8080/api/v1/products/999999
curl.exe -i "http://localhost:8080/api/v1/products?page=-1"
```

Expect `400 Bad Request` with `timestamp`, `status`, `error`, `message`, `path`, and field details for invalid product input; `404 Not Found` for a missing product; and `400 Bad Request` for an invalid page.

### 4. Create and update a warehouse

```powershell
$warehouse = curl.exe -s -X POST http://localhost:8080/api/v1/warehouses `
  -H "Content-Type: application/json" `
  -d '{"code":"WH-MANUAL","name":"Manual Test Warehouse","location":"Pune","capacity":1000}' | ConvertFrom-Json
$warehouse
$warehouseId = $warehouse.id
curl.exe -i http://localhost:8080/api/v1/warehouses
curl.exe -i "http://localhost:8080/api/v1/warehouses/$warehouseId"
curl.exe -i -X PUT "http://localhost:8080/api/v1/warehouses/$warehouseId" `
  -H "Content-Type: application/json" `
  -d '{"name":"Updated Manual Warehouse","location":"Pune","capacity":1200,"active":true}'
```

Expect `201 Created` for create and `200 OK` for list, get, and update. Repeating the create with code `WH-MANUAL` should return `409 Conflict`. A missing warehouse should return `404 Not Found`.

### 5. Check warehouse inventory endpoint

```powershell
curl.exe -i "http://localhost:8080/api/v1/warehouses/$warehouseId/inventory?page=0&size=10"
curl.exe -i "http://localhost:8080/api/v1/warehouses/999999/inventory"
```

The new warehouse should return `200 OK` with an empty paged response (`content: []`, `totalElements: 0`). An unknown warehouse should return `404 Not Found`.

### 6. Run automated tests locally

```powershell
mvn test
```

This runs the Phase 3 service tests and MockMvc controller tests along with the project test suite.

## Swagger and health

- Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)
- Actuator health: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)

## Project layout

```text
com.aniket.wms
├── config
├── controller
├── domain             # Entities, enums, and business exceptions
├── dto                # Validated request and response records
├── exception          # Central REST error mapping
├── mapper             # Explicit entity/DTO conversion
├── repository         # Spring Data JPA persistence
├── security
└── service             # Business logic and transaction boundaries
```

Database migrations are under `src/main/resources/db/migration`. Development and test configuration live in `src/main/resources/application-dev.yml` and `application-test.yml`.

## Design notes

- Controllers translate HTTP requests into service calls and return DTOs; they do not expose JPA entities.
- Services own use cases and transaction boundaries. Product and warehouse writes are transactional, and read operations are marked read-only.
- Domain entities keep fields private and enforce their own core invariants.
- Flyway owns schema changes; Hibernate validates the schema at startup rather than creating it.
- The seeded warehouses and products make basic catalog reads available immediately after startup.
- Security is temporarily configured for local phase development. Do not expose this configuration as a production service; JWT authentication and role-based authorization are part of Phase 6.
