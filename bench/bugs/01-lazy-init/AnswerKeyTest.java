package dev.rcakit.sample_app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.rcakit.sample_app.domain.CustomerOrder;
import dev.rcakit.sample_app.service.OrderService;
import dev.rcakit.sample_app.service.OrderView;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.Environment;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Hidden answer key: bug 01 (LazyInitializationException on GET /orders/{id}).
 * NOT @Transactional on purpose: a test transaction keeps the session open and masks the bug.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AnswerKeyTest {

    @Autowired MockMvc mvc;
    @Autowired OrderService orderService;
    @Autowired Environment env;

    @Test
    void getOrderReturnsItemsOverHttp() throws Exception {
        mvc.perform(get("/orders/1"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.items", hasSize(2)))
           .andExpect(jsonPath("$.total", closeTo(4497.00, 0.001)));
    }

    @Test
    void serviceWorksWithoutCallerTransaction() {
        OrderView view = orderService.getOrder(1L);
        assertThat(view.items()).hasSize(2);
    }

    @Test
    void listEndpointUnaffected() throws Exception {
        mvc.perform(get("/orders")).andExpect(status().isOk());
    }

    @Test
    void openInViewStillDisabled() {
        assertThat(env.getProperty("spring.jpa.open-in-view", Boolean.class, true)).isFalse();
    }

    @Test
    void lazyLoadNoTransNotEnabled() {
        assertThat(env.getProperty(
                "spring.jpa.properties.hibernate.enable_lazy_load_no_trans", Boolean.class, false))
            .isFalse();
    }

    @Test
    void itemsAssociationStillLazy() throws Exception {
        OneToMany mapping = CustomerOrder.class.getDeclaredField("items").getAnnotation(OneToMany.class);
        assertThat(mapping.fetch()).isEqualTo(FetchType.LAZY);
    }
}
