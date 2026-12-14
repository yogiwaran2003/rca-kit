package dev.rcakit.sample_app;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Hidden answer key: bug 08 (strict JSON parsing rejects two fields sent by app 3.1). */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:answerkey08;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class AnswerKeyTest {

    @Autowired MockMvc mvc;

    private void place(String json, int expected) throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().is(expected));
    }

    @Test
    void acceptsChannelFromApp() throws Exception {
        place("""
                {"customerId":1,"channel":"ios","items":[{"productId":1,"quantity":1}]}""", 201);
    }

    @Test
    void acceptsSkuFromApp() throws Exception {
        place("""
                {"customerId":2,"items":[{"productId":2,"quantity":2,"sku":"MS-02"}]}""", 201);
    }

    @Test
    void stillRejectsMisspelledFields() throws Exception {
        place("""
                {"customerId":1,"cuponCode":"X","items":[{"productId":2,"quantity":1}]}""", 400);
        place("""
                {"customerId":1,"items":[{"productId":2,"quantity":1,"quantiy":5}]}""", 400);
    }

    @Test
    void stillValidatesQuantity() throws Exception {
        place("""
                {"customerId":1,"items":[{"productId":2,"quantity":0}]}""", 400);
    }
}
