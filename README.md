# Warehouse Management System

A Java backend REST API for managing products, warehouses, inventory, and customer orders.

## Technology

- Java 17 and Spring Boot 3
- Maven
- PostgreSQL 15 and Flyway
- Spring Web, Data JPA, Validation, and Security

## Current progress

- Phase 1: project setup, domain model, and database schema
- Phase 2: repositories and seed data
- Phase 3: product and warehouse APIs
- Phase 4: inventory operations and stock movement history

## Run locally

Requirements: JDK 17, Maven, and Docker Compose.

Start PostgreSQL:

```powershell
docker compose up -d postgres
```

Start the API:

```powershell
mvn spring-boot:run
```

The API runs at `http://localhost:8080`. The default development database is `wms_db` on port `5432`. Flyway applies the database migrations at startup.

Stop PostgreSQL when finished:

```powershell
docker compose down
```
