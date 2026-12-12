# SUP-4231: Order dates are wrong in the customer portal and our finance export

**Customer:** Menon Home Furnishings, UK office (account MH-48217)
**Reported by:** Kavya Menon <kavya.menon@example.com>, +44 7700 900456
**Severity:** P2 (orders land on the wrong day in finance reconciliation)
**Environment:** production, release 2.6.0 (deployed 2026-12-07)
**Reported:** 2026-12-08 10:20 IST

## Description
Our order #1 was placed on 1 December at about 6:30 pm UK time (we have the
confirmation email). Since this week's update, My Orders shows it as
2 December, 00:00. Our finance team reconciles by order date, so the order now
falls on the wrong day. Every other order is shifted the same way. Before
this week the times were correct.

## Notes from L1 support
- Reproduced at 09:41 IST on 2026-12-08 (logs attached: logs.txt).
- The API returns createdAt = "2026-12-02T00:00:00" for order 1.
- No errors or exceptions in the logs; all responses are 200.
- Release 2.6.0 notes: "order view readability cleanup".
