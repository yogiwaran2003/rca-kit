# SUP-4207: Monitors oversold, and paid orders show as PLACED in order history

**Customer:** Rohan Shetty <rohan.s@example.org>, +91 90000 07202 (account RS-30592)
**Also reported by:** Warehouse team (Bengaluru DC)
**Severity:** P1 (overselling stock; customers charged for items we cannot ship)
**Environment:** production, release 2.5.0 (deployed 2026-12-05)
**Reported:** 2026-12-06 17:20 IST

## Description
Customer: I bought a monitor. Checkout said the order was PAID and my card
was charged, but My Orders shows it as "PLACED".

Warehouse: We started the day with 10 monitors (product 3). The shop confirmed
12 monitor orders and never showed "out of stock". Our admin view still shows
10 monitors in stock.

## Notes from L1 support
- All 12 POST /orders calls for product 3 returned 201; none returned 409.
- A payment exists for every one of those orders.
- No errors or exceptions in the logs. Logs attached (logs.txt).
