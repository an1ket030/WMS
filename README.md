# Warehouse Management System

A Java REST API for products, warehouses, inventory, orders, and user access.

## Requirements

- JDK 17
- Maven
- Docker Compose (PostgreSQL 15)

## Run locally

Start PostgreSQL:

```powershell
docker compose up -d postgres
```

Start the API on port 8081:

```powershell
$env:SERVER_PORT = "8081"
mvn spring-boot:run
```

Flyway creates and seeds the database at startup. The seeded development administrator is `admin@wms.local` with password `Admin@123`. Change development credentials and `JWT_SECRET` before using the service outside local development.

The API base URL is `http://localhost:8081/api/v1`. Swagger UI is at `http://localhost:8081/swagger-ui.html`; use its **Authorize** button with the bearer token returned by `POST /auth/login`.

The API includes `/auth`, `/users`, `/products`, `/warehouses`, `/inventory`, and `/orders` routes. ADMIN manages users and warehouses, MANAGER manages products and inventory and handles order transitions, and STAFF creates orders and picks or ships them.

Database settings can be overridden with `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, and `DB_PASSWORD`. Set `JWT_SECRET` to a private key of at least 32 bytes outside local development.

## Tests and coverage

Run `mvn verify`. PostgreSQL integration tests use Testcontainers and require Docker. JaCoCo writes the coverage report to `target/site/jacoco/index.html`.

## Container image

Build the API image with `docker build -t wms:local .`. Configure the container's database connection and `JWT_SECRET` with environment variables when running it.
