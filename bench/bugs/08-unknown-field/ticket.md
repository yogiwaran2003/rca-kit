# SUP-4342: Some customers cannot check out

**Customer:** Kavya Menon <kavya.menon@example.com>, +44 7700 900456 (account RS-30592)
**Severity:** P1 (lost sales)
**Environment:** production, release 2.11.0
**Reported:** 2026-12-13 10:15 IST

## Description
"I press Place Order and it just says something went wrong." Other customers can
order the same products without any problem.

## Notes from L1 support
- Restarting the app on the phone does not help.
- Stock and payment provider both look healthy.
- A developer suggests relaxing request validation.
