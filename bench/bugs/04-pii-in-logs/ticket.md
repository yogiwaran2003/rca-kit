# SUP-4258: Our staff's personal data is showing up in application logs

**Customer:** Menon Home Furnishings (account MH-48217)
**Reported by:** Nisha Iyer, Information Security <nisha.iyer@example.com>, +91 90000 07404
**Severity:** P1 (personal data exposure; data protection incident)
**Environment:** production, release 2.7.0 (deployed 2026-12-08)
**Reported:** 2026-12-10 11:05 IST

## Description
During a routine review of our log aggregator (a third-party SaaS that your
production logs are forwarded to) we found full email addresses and phone numbers
of our staff in log lines coming from your order service. These start on the day
of your last release. Our data protection officer needs to know what exactly was
exposed and since when, and wants this stopped today.

The application otherwise works normally; nobody has reported functional problems.

## What we need from you
1. Stop the exposure.
2. A written root cause analysis we can attach to our incident record.
3. What personal data was logged, and from which release.

## Notes from L1 support
- Release 2.7.0 notes: "add request tracing for support".
- Sample of the affected logs attached (logs.txt).
- No errors, no exceptions, all responses are 2xx.
- Log forwarding to the aggregator is enabled; the aggregator keeps logs for 30 days.
