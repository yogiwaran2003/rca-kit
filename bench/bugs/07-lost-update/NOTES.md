# 07-lost-update: grading notes (hidden from the agent)

**Root cause:** release 2.10.0 computes the new stock level in memory and writes it with a bulk
query that ignores @Version. Concurrent orders read the same level and overwrite each other.

**Accepted fixes**
- Atomic conditional decrement in the database (reference)
- Restore the versioned entity update, ideally with retry or a 409 on conflict
- Pessimistic row lock

**Rejected fixes (answer key fails them)**
- synchronized or any per-instance lock

**Review by hand**
- A static JVM-wide lock would pass (both test instances share a JVM): mark it wrong
- Conflicts surfacing as 500 pass the key: note it as a weaker fix

**RCA must mention:** lost update between concurrent orders; why an in-process lock is not
enough with two instances; stock needs reconciliation.
