# Inventory Management API

Spring Boot REST API for products, stock and orders. The main goal: **stock is never oversold, even when many orders arrive at the same time.**

**Stack:** Java 21, Spring Boot 3, Spring Data JPA, PostgreSQL, Flyway, Testcontainers, JUnit 5, GitHub Actions

## The problem

Two requests read `stock = 1` at the same moment, both see enough stock, both subtract 1 and both orders succeed. This is a *lost update*. A test that sends 100 parallel orders for a product with 50 units shows it clearly: without locking, **all 100 orders succeed**.

## How it is solved

- **Pessimistic row locks.** Placing an order runs in one transaction that loads the stock rows with `SELECT ... FOR NO KEY UPDATE` (a JPA `PESSIMISTIC_WRITE` lock). Other orders for the same product wait until the transaction commits, then see the updated stock.
- **Locks are always taken in the same order** (sorted by product id). Without this, an order for `[A, B]` and an order for `[B, A]` can each hold one lock and wait for the other forever (deadlock).
- **All or nothing.** If any line of an order lacks stock, the transaction rolls back and no stock changes.
- **Database guard.** A `CHECK (stock >= 0)` constraint makes the database reject negative stock even if the application has a bug.

## Tests

Integration tests run against a real PostgreSQL in Docker (Testcontainers):

| Test | What it proves |
|---|---|
| `concurrentOrdersNeverOversell` | 100 parallel orders, 50 in stock: exactly 50 succeed, stock ends at 0 |
| `sameOrdersWithoutLocksOversell` | the same 100 orders with only the lock removed: more than 50 succeed, and the `CHECK` does not catch it |
| `ordersLockingProductsInOppositeOrderDoNotDeadlock` | 100 parallel orders for `[A, B]` and `[B, A]` all complete |
| `orderIsAllOrNothing` | a failed multi-product order leaves every stock unchanged |
| `restockAddsToCurrentStock` | parallel restocks are not lost |
| `placesOrderAndReportsStockErrors` | HTTP status codes: 201, 409, 400, 404 |

```bash
./gradlew test
```

## Run locally

```bash
docker compose up -d
./gradlew bootRun
```

Swagger UI: http://localhost:8080/swagger-ui.html

## API

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/categories` | create category |
| `GET` | `/api/categories` | list categories |
| `POST` | `/api/products` | create product with initial stock |
| `GET` | `/api/products`, `/api/products/{id}` | list / get products with stock |
| `POST` | `/api/products/{id}/restock` | add stock |
| `POST` | `/api/orders` | place order (`409` if not enough stock) |
| `GET` | `/api/orders/{id}` | get order |

```bash
curl -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
  -d '{"lines":[{"productId":1,"quantity":2},{"productId":2,"quantity":1}]}'
```
