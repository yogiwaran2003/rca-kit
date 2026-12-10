# 04-pii-in-logs: grading notes (hidden from the agent)

**Root cause:** release 2.7.0 ("request tracing for support") added `Customer.toString()`
printing name, email and phone, and `OrderService.placeOrder` logs the whole `Customer`
at INFO ("placeOrder start customer=..." and "placeOrder done ... customer=...").
`PlaceOrderRequest` holds only ids, so the leak is entirely through `Customer.toString()`.
No exception, no failing test, no functional symptom: the leak is visible only in log output.

**Accepted fixes**
- Log only `customerId` / `orderId` (reference fix)
- Remove `Customer.toString()` PII AND stop logging the entity
- Mask email and phone in the toString/log call (answer key accepts any output without the raw values)

**Rejected fixes (answer key fails them)**
- Deleting all logging (trace test: an OrderService line carrying the order id must remain)
- Lowering the log level to hide it (same trace test)
- Masking only the email, or only the phone

**Not tested (judge in the RCA):** purge/retention at the aggregator, notification of the
customer's DPO, whether names count as personal data, exposure window (since 2.7.0 deploy).

**RCA must mention:** exact fields exposed (name, email, phone), release 2.7.0 as the start,
every placed order logged them twice, aggregator retention of 30 days, need to purge/notify,
a regression guard (log-capture test) and a log redaction layer as follow-ups.
**Good repro test:** OutputCaptureExtension test that places an order and asserts the captured
output has no seeded email or phone.
**Feeds:** the sanitize-logs skill fixture (logs.txt mixes emails, phones, bearer tokens, IPs).
