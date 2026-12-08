package dev.rcakit.sample_app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

/**
 * Hidden answer key: bug 02 (@Transactional self-invocation in OrderService.placeOrder).
 * NOT @Transactional on purpose: checks what is actually committed to the database.
 * Uses before/after deltas so it does not depend on other test classes' data.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AnswerKeyTest {

    private static final long KEYBOARD = 1, MOUSE = 2, MONITOR = 3;

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private int stock(long productId) {
        return jdbc.queryForObject("select stock from product where id = ?", Integer.class, productId);
    }

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }

    private long latestOrderId() {
        return jdbc.queryForObject("select max(id) from orders", Long.class);
    }

    private static String order(long productId, int qty) {
        return "{\"customerId\":1,\"items\":[{\"productId\":" + productId + ",\"quantity\":" + qty + "}]}";
    }

    private void place(String json, ResultMatcher expected) throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(json))
           .andExpect(expected);
    }

    @Test
    void placingAnOrderDecrementsStock() throws Exception {
        int before = stock(MOUSE);
        place(order(MOUSE, 2), status().is2xxSuccessful());
        assertThat(stock(MOUSE)).isEqualTo(before - 2);
    }

    @Test
    void placedOrderIsPersistedAsPaid() throws Exception {
        place(order(KEYBOARD, 1), status().is2xxSuccessful());
        long id = latestOrderId();
        String persisted = jdbc.queryForObject("select status from orders where id = ?", String.class, id);
        assertThat(persisted).isEqualTo("PAID");
        assertThat(jdbc.queryForObject("select count(*) from payment where order_id = ?", Long.class, id))
            .isEqualTo(1L);
    }

    @Test
    void cannotOversell() throws Exception {
        int left = stock(MONITOR);
        for (int i = 0; i < left; i++) {
            place(order(MONITOR, 1), status().is2xxSuccessful());
        }
        place(order(MONITOR, 1), status().isConflict());
        assertThat(stock(MONITOR)).isZero();
    }

    @Test
    void failedMultiItemOrderLeavesNoTrace() throws Exception {
        int keyboard = stock(KEYBOARD);
        long orders = count("orders");
        long payments = count("payment");

        place("{\"customerId\":1,\"items\":[{\"productId\":1,\"quantity\":1},{\"productId\":3,\"quantity\":100000}]}",
              status().isConflict());

        assertThat(stock(KEYBOARD)).isEqualTo(keyboard);
        assertThat(count("orders")).isEqualTo(orders);
        assertThat(count("payment")).isEqualTo(payments);
    }
}
