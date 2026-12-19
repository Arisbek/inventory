package com.example.Inventory;

import com.example.Inventory.service.CatalogService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class OrderApiTest extends IntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    CatalogService catalog;

    @Test
    void placesOrderAndReportsStockErrors() throws Exception {
        Long categoryId = catalog.createCategory("Books").id();
        Long productId = catalog.createProduct("Clean Code", categoryId, 3).id();

        mvc.perform(post("/api/orders").header("Idempotency-Key", "order-1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"productId\":%d,\"quantity\":2}]}".formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lines[0].quantity").value(2));

        mvc.perform(get("/api/products/{id}", productId))
                .andExpect(jsonPath("$.stock").value(1));

        mvc.perform(post("/api/orders").header("Idempotency-Key", "order-2").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"productId\":%d,\"quantity\":2}]}".formatted(productId)))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/orders").header("Idempotency-Key", "order-3").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"productId\":%d,\"quantity\":0}]}".formatted(productId)))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/orders").header("Idempotency-Key", "order-4").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"productId\":999,\"quantity\":1}]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void retryWithSameKeyReturnsSameOrder() throws Exception {
        Long categoryId = catalog.createCategory("Books").id();
        Long productId = catalog.createProduct("Refactoring", categoryId, 5).id();

        String first = mvc.perform(order("key-1", productId, 1))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String retry = mvc.perform(order("key-1", productId, 1))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<Integer>read(retry, "$.id")).isEqualTo(JsonPath.<Integer>read(first, "$.id"));
        assertThat(stockOf(productId)).isEqualTo(4);

        mvc.perform(order("key-1", productId, 2)).andExpect(status().isConflict());
        mvc.perform(order(" ", productId, 1)).andExpect(status().isBadRequest());
        mvc.perform(order("k".repeat(101), productId, 1)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"productId\":%d,\"quantity\":1}]}".formatted(productId)))
                .andExpect(status().isBadRequest());
        assertThat(stockOf(productId)).isEqualTo(4);
    }

    private static MockHttpServletRequestBuilder order(String key, Long productId, int quantity) {
        return post("/api/orders").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
                .content("{\"lines\":[{\"productId\":%d,\"quantity\":%d}]}".formatted(productId, quantity));
    }
}
