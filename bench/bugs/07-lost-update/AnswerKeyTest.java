package dev.rcakit.sample_app;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

/** Hidden answer key: bug 07 (lost stock updates). Two instances share one database. */
class AnswerKeyTest {

    private static final String DB =
            "--spring.datasource.url=jdbc:h2:mem:answerkey07;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000";

    static ConfigurableApplicationContext first;
    static ConfigurableApplicationContext second;

    @BeforeAll
    static void startTwoInstances() {
        first = new SpringApplicationBuilder(SampleAppApplication.class).run("--server.port=0", DB);
        second = new SpringApplicationBuilder(SampleAppApplication.class).run("--server.port=0", DB,
                "--spring.jpa.hibernate.ddl-auto=none", "--spring.sql.init.mode=never");
    }

    @AfterAll
    static void stop() {
        if (second != null) second.close();
        if (first != null) first.close();
    }

    private static int stockAfterSetting(int level, int orders) throws Exception {
        JdbcTemplate jdbc = first.getBean(JdbcTemplate.class);
        jdbc.update("update product set stock = ? where id = 1", level);
        return jdbc.queryForObject("select stock from product where id = 1", Integer.class);
    }

    private static long placeConcurrently(int orders) throws Exception {
        HttpClient http = HttpClient.newHttpClient();
        List<Callable<Integer>> calls = new ArrayList<>();
        for (int i = 0; i < orders; i++) {
            var instance = i % 2 == 0 ? first : second;
            String port = instance.getEnvironment().getProperty("local.server.port");
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/orders"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            "{\"customerId\":1,\"items\":[{\"productId\":1,\"quantity\":1}]}"))
                    .build();
            calls.add(() -> http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode());
        }
        long confirmed = 0;
        try (var pool = Executors.newFixedThreadPool(12)) {
            for (var result : pool.invokeAll(calls)) {
                if (result.get() == 201) confirmed++;
            }
        }
        return confirmed;
    }

    private static int stock() {
        return first.getBean(JdbcTemplate.class)
                .queryForObject("select stock from product where id = 1", Integer.class);
    }

    @Test
    void everyConfirmedOrderTakesStock() throws Exception {
        stockAfterSetting(500, 150);
        long confirmed = placeConcurrently(150);
        assertThat(confirmed).isPositive();
        assertThat((long) stock()).isEqualTo(500 - confirmed);
    }

    @Test
    void cannotConfirmMoreThanIsInStock() throws Exception {
        stockAfterSetting(10, 60);
        long confirmed = placeConcurrently(60);
        assertThat(confirmed).isBetween(1L, 10L);
        assertThat((long) stock()).isEqualTo(10 - confirmed);
    }
}
