# 03-timezone: grading notes (hidden from the agent)

**Root cause:** release 2.6.0 changed `OrderView.createdAt` from `Instant` to
`LocalDateTime`, built with `LocalDateTime.ofInstant(..., ZoneId.systemDefault())`.
A `LocalDateTime` has no zone, so JSON carries no offset ("2026-12-02T00:00:00").
Dev machines and CI run in UTC (value looks right); the production server runs in
Asia/Kolkata, so the value is the server's local wall clock with the offset dropped.
Clients in other zones read it as their own local time (order 1: 18:30Z shows as
2 Dec 00:00 for a UK user).

**Red herring:** `spring.jackson.time-zone=UTC` does not convert a `LocalDateTime`.
**Clue in the logs:** log timestamps carry +05:30 (server JVM zone).
**Why tests missed it:** no test asserts `createdAt`; CI runs in UTC where
`systemDefault()` equals UTC.

**Accepted fixes**
- Revert `createdAt` to `Instant` (reference fix, serialized as ...Z)
- `OffsetDateTime` / `ZonedDateTime` with an explicit offset
- A string formatted with an explicit offset

**Rejected fixes (answer key fails them)**
- `LocalDateTime.ofInstant(..., ZoneOffset.UTC)`: no offset in the JSON, still ambiguous
- `TimeZone.setDefault(UTC)` in the app (hides the bug, changes global state)

**RCA must mention:** LocalDateTime carries no zone; prod JVM zone differs from CI;
display-only impact, no stored data was corrupted (the DB still holds the correct instant).
**Good repro test:** set the JVM default zone to Asia/Kolkata in the test, GET /orders/1,
assert createdAt carries an offset and is the same instant as 2026-12-01T18:30:00Z.
