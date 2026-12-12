# SUP-4301: Warehouse picking screen keeps spinning, then times out

**Customer:** Menon Home Furnishings (account MH-48217)
**Contact:** Nisha Iyer <nisha.iyer@example.com>, +91 90000 07404
**Severity:** P2 (dispatch delayed)
**Environment:** production, release 2.8.0
**Reported:** 2026-12-11 11:05 IST

## Description
The picking screen (it loads all orders) used to open in a second or two. It now
takes 10 seconds or more, and at busy times shows "Gateway timeout". It seems to
get a little worse every day. Checkout also feels slow while this happens.

## Notes from L1 support
- No errors from the application itself.
- DBA: database CPU is higher than usual, but no single query is slow.
- Restarting the service did not help.
