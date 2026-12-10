# Writing the failing test

- Assert the correct behaviour, not the current exception, so the test passes once fixed.
- Use the smallest level that still goes through the real proxies and serialization the bug needs.
- Do not put `@Transactional` on the test. It keeps a session open and rolls back, hiding lazy-loading and commit bugs. Clean up data explicitly.
- Logs: `@ExtendWith(OutputCaptureExtension.class)` and assert on `CapturedOutput`.
- Query counts: enable `hibernate.generate_statistics` and assert on prepared statement count.
- Concurrency: start threads together with a `CountDownLatch`, and bound every wait.
- Time: use fixed instants and assert on the offset or zone.
- Put it in a new file named after the symptom. Run: `./mvnw -q test -Dtest=ClassName`

## Spring Boot 4
- `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc` (starter `spring-boot-starter-webmvc-test`)
- Use `@MockitoBean`; `@MockBean` is gone.
