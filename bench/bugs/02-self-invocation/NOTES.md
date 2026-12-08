# 02-self-invocation: grading notes (hidden from the agent)

**Root cause:** release 2.5.0 split `OrderService.placeOrder` for a "fail fast" customer
check. `@Transactional` moved to the new `createOrder`, which `placeOrder` calls via
`this`. Self-invocation bypasses the Spring proxy, so no transaction is opened:
- each repository call commits on its own; `Product` from `findById` is detached, so
  `removeStock` is never flushed (stock never decreases, overselling)
- `markPaid()` runs after `orders.save()` on a detached order, so status is never persisted
- nothing is atomic: payment rows are written, order status and stock are not
No exception is thrown, so the logs show only 2xx responses.

**Why tests missed it:** `OrderApiTest` checks the POST response (built from the
in-memory object, which says PAID), never persisted stock or status.

**Accepted fixes**
- `@Transactional` back on `placeOrder` (reference, 1 line)
- Inline `createOrder` back into `placeOrder` under one `@Transactional`
- Move `createOrder` to a separate bean, self-injection via the proxy, or `TransactionTemplate`

**Rejected fixes (answer key fails them)**
- Explicit `products.save(...)` / `orders.save(...)` calls without a surrounding
  transaction: a failed 2-item order leaves item 1's stock decremented

**RCA must mention:** self-invocation bypasses the transactional proxy; the 2.5.0 refactor;
data repair needed (oversold product 3, orders stuck in the wrong status).
**Good repro test:** non-transactional test that places an order then reads stock and
status from the database (repository or JDBC), or the oversell loop.
