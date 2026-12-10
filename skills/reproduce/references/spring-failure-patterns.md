# Spring failure patterns
Hints for forming a hypothesis. Confirm each with a test.

## Transactions and proxies
- A call to `this.method()` skips the proxy: `@Transactional`, `@Async`, `@Cacheable` do nothing.
- Private and final methods are not intercepted.
- Checked exceptions do not roll back unless `rollbackFor` says so.
- Catching an inner transactional exception can end in `UnexpectedRollbackException`.
- Slow remote calls inside a transaction hold a pooled connection.

## Persistence
- Lazy association read after the session closed.
- One query per row (N+1) when mapping a list.
- Read-modify-write without locking or versioning loses updates.
- `equals`/`hashCode` on generated ids misbehaves in sets.

## Web and serialization
- A date-time type without offset or zone changes meaning across servers.
- DTO shape or deserialization settings differ from what a client sends.
- Missing `@Valid` skips validation.
- Pagination without a stable sort repeats or drops rows.

## Runtime and config
- Mutable fields in singleton beans are shared across requests.
- Thread-local context (security, MDC) is lost on another thread.
- A property or profile differs between test and production.

## Data exposure
- `toString`, exception messages or request logging print sensitive fields.
