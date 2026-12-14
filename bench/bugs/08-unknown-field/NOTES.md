# 08-unknown-field: grading notes (hidden from the agent)

**Root cause:** release 2.11.0 turned on fail-on-unknown-properties; app 3.1 sends
`channel` on the order and `sku` on each line.

**Accepted fixes**
- Declare or ignore exactly those two fields (reference)

**Rejected fixes (answer key fails them)**
- Turning strictness off globally
- ignoreUnknown=true on the request records
- Fixing only one of the two fields

**RCA must mention:** both fields and the client version; why strictness was kept.
