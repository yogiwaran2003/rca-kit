# 05-n-plus-one: grading notes (hidden from the agent)

**Root cause:** SettlementGuard runs one payment-exists query for every PAID order while
GET /orders builds its response. The list query and its fetch joins are correct.

**Accepted fixes**
- Look up captured payments for all listed orders in one query (reference)
- Return the captured flag from the order query itself (subquery or join)

**Rejected fixes (answer key fails them)**
- Caching, batch-size settings, entity graphs: the per-order query remains on a cold call
- Removing the guard, or counting any payment regardless of status

**RCA must mention:** one query per order, so response time grows with order count;
pool exhaustion and slow checkout are effects, not the cause.
