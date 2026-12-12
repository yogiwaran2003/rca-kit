package dev.rcakit.sample_app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.zaxxer.hikari.HikariDataSource;
import dev.rcakit.sample_app.risk.RiskClient;
import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Hidden answer key: bug 06 (remote risk screening while a DB connection is held). */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:answerkey06;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class AnswerKeyTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @MockitoBean RiskClient risk;

    private int stock(long id) {
        return jdbc.queryForObject("select stock from product where id = ?", Integer.class, id);
    }

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }

    private void place(String items, int expected) throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":2,\"items\":[" + items + "]}"))
                .andExpect(status().is(expected));
    }

    private static final String TWO_MICE = "{\"productId\":2,\"quantity\":2}";

    @Test
    void noConnectionIsHeldDuringScreening() throws Exception {
        AtomicInteger held = new AtomicInteger(-1);
        when(risk.approve(anyLong(), any())).thenAnswer(call -> {
            held.set(dataSource.unwrap(HikariDataSource.class).getHikariPoolMXBean().getActiveConnections());
            return true;
        });
        place(TWO_MICE, 201);
        assertThat(held.get()).isZero();
    }

    @Test
    void approvedOrderIsSavedAndScreenedWithItsTotal() throws Exception {
        when(risk.approve(anyLong(), any())).thenReturn(true);
        int before = stock(2);
        place(TWO_MICE, 201);
        assertThat(stock(2)).isEqualTo(before - 2);
        assertThat(jdbc.queryForObject("select status from orders where id = (select max(id) from orders)",
                String.class)).isEqualTo("PAID");
        verify(risk).approve(eq(2L), argThat(a -> a.compareTo(new BigDecimal("1998.00")) == 0));
    }

    @Test
    void declinedOrderLeavesNoTrace() throws Exception {
        when(risk.approve(anyLong(), any())).thenReturn(false);
        int mice = stock(2);
        long orders = count("orders");
        long payments = count("payment");
        place(TWO_MICE, 422);
        assertThat(stock(2)).isEqualTo(mice);
        assertThat(count("orders")).isEqualTo(orders);
        assertThat(count("payment")).isEqualTo(payments);
    }

    @Test
    void failedMultiItemOrderLeavesNoTrace() throws Exception {
        when(risk.approve(anyLong(), any())).thenReturn(true);
        int keyboards = stock(1);
        long orders = count("orders");
        place("{\"productId\":1,\"quantity\":1},{\"productId\":3,\"quantity\":100000}", 409);
        assertThat(stock(1)).isEqualTo(keyboards);
        assertThat(count("orders")).isEqualTo(orders);
    }
}
