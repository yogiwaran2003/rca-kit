# SUP-4330: Shelf count is lower than the system says

**Customer:** Tara, Menon Home Furnishings (account MH-48217) <tara.v@example.net>, +91 90000 07202
**Severity:** P1 (orders confirmed that cannot be shipped)
**Environment:** production, release 2.10.0, two instances behind a load balancer
**Reported:** 2026-12-12 17:05 IST

## Description
Today's stock count found fewer keyboards on the shelf than the system shows. Some
confirmed orders cannot be shipped. It happens on busy days, never on quiet ones.

## Notes from L1 support
- No errors in the logs. Every affected order was confirmed normally.
- Manual counts were correct before release 2.10.0.
- A developer suggests making order placement `synchronized`.
