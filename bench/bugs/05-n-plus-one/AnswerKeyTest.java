package dev.rcakit.sample_app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** Hidden answer key: bug 05 (one payment query per order on GET /orders). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:answerkey05;DB_CLOSE_DELAY=-1",
        "spring.jpa.properties.hibernate.generate_statistics=true"})
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AnswerKeyTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManagerFactory emf;

    long uncaptured;

    private long max(String table) {
        return jdbc.queryForObject("select max(id) from " + table, Long.class);
    }

    private long paidOrder(int n, String paymentStatus) {
        jdbc.update("insert into customer (name, email, phone) values (?, ?, ?)",
                "Bench " + n, "bench." + n + "@example.com", "000");
        long customer = max("customer");
        jdbc.update("insert into product (name, price, stock, version) values (?, 10.00, 5, 0)", "Item " + n);
        long product = max("product");
        jdbc.update("insert into orders (customer_id, status, created_at) values (?, 'PAID', current_timestamp)", customer);
        long order = max("orders");
        jdbc.update("insert into order_item (order_id, product_id, quantity, unit_price) values (?, ?, 1, 10.00)", order, product);
        jdbc.update("insert into payment (order_id, amount, status, created_at) values (?, 10.00, ?, current_timestamp)",
                order, paymentStatus);
        return order;
    }

    @BeforeAll
    void seed() {
        for (int i = 0; i < 25; i++) {
            paidOrder(i, "CAPTURED");
        }
        uncaptured = paidOrder(99, "FAILED");
    }

    @Test
    void listingDoesNotQueryPerOrder() throws Exception {
        Statistics stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
        mvc.perform(get("/orders")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(27));
        assertThat(stats.getPrepareStatementCount()).isLessThanOrEqualTo(6);
    }

    @Test
    void uncapturedOrderIsNotShownAsPaid() throws Exception {
        mvc.perform(get("/orders/" + uncaptured)).andExpect(jsonPath("$.status").value("PLACED"));
        mvc.perform(get("/orders"))
                .andExpect(jsonPath("$[?(@.id == " + uncaptured + ")].status").value("PLACED"))
                .andExpect(jsonPath("$[?(@.id == 1)].status").value("PAID"));
    }
}
