# SUP-4182: Order details page fails to load

**Customer:** Menon Home Furnishings (account MH-48217)
**Reported by:** Kavya Menon <kavya.menon@example.com>, +91 90000 07101
**Severity:** P2 (customers cannot view order details)
**Environment:** production, release 2.4.1 (deployed 2026-12-04)
**Reported:** 2026-12-05 15:02 IST

## Description
Since yesterday's release, opening any order's details page shows
"Something went wrong". The orders list page still loads fine and
shows all our orders with the correct totals. Clicking any single order fails.

Our team cannot confirm item quantities with our warehouse until
this is fixed.

## Steps to reproduce (from customer)
1. Log in, go to My Orders. The list loads.
2. Click order #1. The error page appears.

## Notes from L1 support
- Reproduced for order 1 and order 2 at 09:14 UTC.
- API returns HTTP 500 for GET /orders/{id}; GET /orders returns 200.
- Logs attached (logs.txt).
