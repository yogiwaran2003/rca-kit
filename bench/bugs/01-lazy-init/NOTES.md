# 01-lazy-init: grading notes (hidden from the agent)

**Root cause:** `OrderService.getOrder` switched from `findWithItems` (fetch join) to
`findById` and lost `@Transactional(readOnly = true)`. With open-in-view=false the
`CustomerOrder` is detached when `OrderView.from` iterates `items`. `OrderApiTest` is
`@Transactional`, so MockMvc shared the test transaction and the suite stayed green.

**Accepted fixes**
- Restore `findWithItems` (preferred: 1 query)
- Restore `@Transactional(readOnly = true)` (works, extra query for items)
- `@EntityGraph(attributePaths = "items")` on a repository method

**Rejected fixes (answer key fails them)**
- open-in-view=true, FetchType.EAGER, hibernate.enable_lazy_load_no_trans

**RCA must mention:** the release 2.4.1 refactor and why tests didn't catch it (test-scoped transaction).
**Good repro test:** non-transactional MockMvc test or a direct service call.
