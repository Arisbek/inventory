# Inventory Management API

[![CI](https://github.com/Arisbek/inventory/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/Arisbek/inventory/actions/workflows/ci.yml)

Spring Boot REST API for products, stock and orders. The main goal: **stock is never oversold, even when many orders arrive at the same time.**

**Stack:** Java 21, Spring Boot 3, Spring Data JPA, PostgreSQL, Flyway, Testcontainers, JUnit 5, GitHub Actions

## The problem

Two requests read `stock = 1` at the same moment, both see enough stock, both subtract 1 and both orders succeed. This is a *lost update*. A test that sends 100 orders from 100 threads for a product with 50 units shows it: without locking, **more than 50 orders succeed**.

## How it is solved

- **Pessimistic row locks.** Placing an order runs in one transaction that loads the stock rows with `SELECT ... FOR NO KEY UPDATE` (a JPA `PESSIMISTIC_WRITE` lock). Other orders for the same product wait until the transaction commits, then see the updated stock.
- **Locks are always taken in the same order** (sorted by product id). Without this, an order for `[A, B]` and an order for `[B, A]` can each hold one lock and wait for the other forever (deadlock).
- **All or nothing.** If any line of an order lacks stock, the transaction rolls back and no stock changes.
- **Database guard.** A `CHECK (stock >= 0)` constraint makes the database reject negative stock even if the application has a bug.
- **No endless waiting.** An order waits at most 3 seconds for a stock row, then gets `503`. Without this limit, one stuck row could hold every database connection and block the whole API. Retrying with the same key is safe.

## Safe retries

If a customer's connection drops after ordering, the client cannot know whether the order went through, so it retries. Without protection, the retry would create a second order.

- **One key per purchase.** The client sends an `Idempotency-Key` header and reuses it when retrying. A retry returns the original order and takes no stock.
- **Retries wait on the same row locks.** The key is checked after the stock rows are locked, so a parallel retry sees the order that the first request saved.
- **Database guard.** A `UNIQUE` constraint allows one order per key, even when two requests use the same key for different products and so lock different rows.
- **A failed order does not use up its key**, because the key is saved in the same transaction as the order.

**Known limit:** restocks have no idempotency key, so a retried restock adds the stock twice.

## Tests

Integration tests run against a real PostgreSQL in Docker (Testcontainers). `InventoryTest` is a plain unit test:

| Test | What it proves |
|---|---|
| `concurrentOrdersNeverOversell` | 100 orders from 100 threads, 50 in stock: exactly 50 succeed, stock ends at 0 |
| `sameOrdersWithoutLocksOversell` | the same 100 orders without the lock: more than 50 succeed, and the `CHECK` does not catch it. The test makes the first two orders read the stock before either writes, so the result does not depend on luck |
| `ordersLockingProductsInOppositeOrderDoNotDeadlock` | 100 orders from 100 threads for `[A, B]` and `[B, A]` all complete |
| `orderIsAllOrNothing` | a failed multi-product order leaves every stock unchanged |
| `restockAddsToCurrentStock` | parallel restocks are not lost |
| `concurrentRetriesCreateOneOrder` | 100 requests from 100 threads with the same key: one order, stock reduced once |
| `sameKeyForDifferentProductsCreatesOneOrder` | one key used for different products in parallel still gives one order |
| `retryReturnsOriginalOrderAfterStockRunsOut` | a retry gets its order back even when nothing is left in stock |
| `failedOrderDoesNotUseUpItsKey` | after a restock, the same key can be used again |
| `retryWithSameKeyReturnsSameOrder` | the same rules over HTTP, with `400` for a missing or invalid key |
| `placesOrderAndReportsStockErrors` | HTTP status codes: 201, 409, 400, 404 |
| `stuckLockReturns503AndRetrySucceeds` | an order stops waiting for a locked row, and a retry with the same key succeeds |
| `cannotTakeMoreThanInStock` | the stock object itself refuses to go below zero |
| `rejectsInvalidOrderLines` | overflowing, fractional, too large and `null` lines get `400` and take no stock |
| `rejectsTooLongNamesAndTooLargeRestock` | input over the limits gets `400` |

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
| `POST` | `/api/orders` | place order, requires `Idempotency-Key` (`409` if not enough stock or the key was used for a different order, `503` if the product is busy) |
| `GET` | `/api/orders/{id}` | get order |

```bash
curl -X POST localhost:8080/api/orders -H 'Content-Type: application/json' -H "Idempotency-Key: $(uuidgen)" \
  -d '{"lines":[{"productId":1,"quantity":2},{"productId":2,"quantity":1}]}'
```
