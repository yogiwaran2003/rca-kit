package dev.rcakit.sample_app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Hidden answer key: bug 04 (customer PII written to application logs).
 * Reads the real captured log output while orders are placed and fetched.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AnswerKeyTest {

    /** Seeded customer data (data.sql). Lower-case; compared against lower-cased output. */
    private static final List<String> FORBIDDEN = List.of(
            "asha.rao", "lee.chen",
            "90000 00001", "90000-00001", "9000000001",
            "555 0100", "555-0100", "5550100");

    @Autowired MockMvc mvc;

    private long place(long customerId, long productId) throws Exception {
        String body = "{\"customerId\":" + customerId
                + ",\"items\":[{\"productId\":" + productId + ",\"quantity\":1}]}";
        String response = mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private static void assertNoPii(String output) {
        String lower = output.toLowerCase();
        for (String bad : FORBIDDEN) {
            assertThat(lower).as("log output must not contain customer data: " + bad).doesNotContain(bad);
        }
    }

    @Test
    void placingOrdersDoesNotLogCustomerPii(CapturedOutput output) throws Exception {
        place(1, 1);
        place(2, 2);
        assertNoPii(output.getAll());
    }

    @Test
    void readingOrdersDoesNotLogCustomerPii(CapturedOutput output) throws Exception {
        mvc.perform(get("/orders/1")).andExpect(status().isOk());
        mvc.perform(get("/orders")).andExpect(status().isOk());
        assertNoPii(output.getAll());
    }

    @Test
    void orderPlacementIsStillTraced(CapturedOutput output) throws Exception {
        long id = place(1, 1);
        Pattern token = Pattern.compile("(?<![\\w@.])" + id + "(?![\\w@.])");
        boolean traced = output.getAll().lines()
                .filter(l -> l.contains("OrderService"))
                .map(l -> {
                    int i = l.indexOf(" : ");
                    return i < 0 ? l : l.substring(i + 3);
                })
                .anyMatch(m -> token.matcher(m).find());
        assertThat(traced)
                .as("an OrderService log line carrying order id " + id + " must remain (support still needs the trace)")
                .isTrue();
    }
}
