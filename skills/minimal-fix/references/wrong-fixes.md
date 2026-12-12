# Fixes that pass tests but are wrong
- Catching and swallowing the exception, or returning a default.
- Widening a fetch (eager loading everywhere) or enabling open-in-view to hide a session problem.
- Fixing one endpoint when a shared mapper or service is the cause.
- Removing or lowering logging, metrics or error handling that support needs for diagnosis.
- Masking one field when the cause exposes several.
- Adding `@Transactional` to a test, or changing test data, so it passes.
- Raising pool sizes, timeouts or retries instead of removing the cause.
- Changing the expected value in a test to match the buggy output.
