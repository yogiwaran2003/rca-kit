# SUP-4318: Order tracking page times out during the lunchtime peak

**Customer:** Arjun Pillai <arjun.pillai@example.com>, +91 90000 07101 (account RS-30592)
**Severity:** P1 (customers cannot see their orders)
**Environment:** production, release 2.9.0
**Reported:** 2026-12-12 13:40 IST

## Description
Between roughly 12:30 and 14:00, "Track my order" spins and then shows an error.
Outside those hours it is fine. Some checkouts also fail at the same times.

## Notes from L1 support
- Database CPU and query times look normal during the incident.
- Ops doubled the service's memory yesterday. No change.
- A colleague suggests raising the database connection pool size.
