# 06-pool-exhaustion: grading notes (hidden from the agent)

**Root cause:** RiskScreeningListener calls the remote risk service synchronously inside the
placeOrder transaction, so each checkout holds a DB connection for the whole call. A slow
provider empties the pool and unrelated reads (order tracking) time out.

**Accepted fixes**
- Screen before opening the transaction (reference)
- Any design that holds no connection during the call and keeps both rules below

**Rejected fixes (answer key fails them)**
- Bigger pool or longer timeout
- @Async or after-commit listener: declined orders are saved
- Removing @Transactional: partial orders

**RCA must mention:** the slow provider triggered it; holding a connection across the call
is the cause; tracking failures are a side effect. A call timeout is a sensible follow-up.
