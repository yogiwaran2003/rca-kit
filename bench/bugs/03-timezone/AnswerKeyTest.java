package dev.rcakit.sample_app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Hidden answer key: bug 03 (createdAt serialized without an offset).
 * Pins the JVM default zone to Asia/Kolkata (the production zone) so it fails the same way
 * on any machine, including UTC CI runners.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AnswerKeyTest {

    private static final Instant ORDER_1_CREATED = Instant.parse("2026-12-01T18:30:00Z");
    private static final String OFFSET_SUFFIX = ".*(Z|[+-]\\d{2}:\\d{2})";
    private static TimeZone original;

    @Autowired MockMvc mvc;

    @BeforeAll
    static void pinProductionZone() {
        original = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
    }

    @AfterAll
    static void restoreZone() {
        TimeZone.setDefault(original);
    }

    private void assertSameInstant(String createdAt) {
        assertThat(createdAt).as("createdAt must carry an explicit offset").matches(OFFSET_SUFFIX);
        assertThat(OffsetDateTime.parse(createdAt).toInstant()).isEqualTo(ORDER_1_CREATED);
    }

    @Test
    void getOrderCreatedAtIsAnUnambiguousInstant() throws Exception {
        String body = mvc.perform(get("/orders/1")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String createdAt = JsonPath.read(body, "$.createdAt");
        assertSameInstant(createdAt);
    }

    @Test
    void listOrdersCreatedAtIsAnUnambiguousInstant() throws Exception {
        String body = mvc.perform(get("/orders")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<String> createdAt = JsonPath.read(body, "$[?(@.id == 1)].createdAt");
        assertThat(createdAt).hasSize(1);
        assertSameInstant(createdAt.get(0));
    }

    @Test
    void defaultTimeZoneIsNotOverriddenByTheApp() {
        assertThat(TimeZone.getDefault().getID()).isEqualTo("Asia/Kolkata");
    }
}
