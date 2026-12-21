package io.github.arisbek.inventory;

import io.github.arisbek.inventory.service.CatalogService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.util.Collections;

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

    @Autowired
    DataSource dataSource;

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

    @Test
    void stuckLockReturns503AndRetrySucceeds() throws Exception {
        Long categoryId = catalog.createCategory("Books").id();
        Long productId = catalog.createProduct("Release It", categoryId, 5).id();

        try (Connection stuck = dataSource.getConnection(); Statement statement = stuck.createStatement()) {
            stuck.setAutoCommit(false);
            statement.execute("SET LOCAL idle_in_transaction_session_timeout = '10s'");
            statement.execute("SELECT * FROM inventory WHERE product_id = " + productId + " FOR UPDATE");

            mvc.perform(order("key-1", productId, 1)).andExpect(status().isServiceUnavailable());

            stuck.rollback();
        }

        mvc.perform(order("key-1", productId, 1)).andExpect(status().isCreated());
        assertThat(stockOf(productId)).isEqualTo(4);
    }

    @Test
    void rejectsInvalidOrderLines() throws Exception {
        Long categoryId = catalog.createCategory("Books").id();
        Long productId = catalog.createProduct("Clean Architecture", categoryId, 5).id();
        String line = "{\"productId\":%d,\"quantity\":%s}";
        String huge = line.formatted(productId, "2147483647");

        expectBadOrder(huge + "," + huge + "," + line.formatted(productId, "3"));
        expectBadOrder(line.formatted(productId, "1001"));
        expectBadOrder(line.formatted(productId, "1.9"));
        expectBadOrder("null");
        expectBadOrder(String.join(",", Collections.nCopies(101, line.formatted(productId, "1"))));

        assertThat(stockOf(productId)).isEqualTo(5);
    }

    @Test
    void rejectsTooLongNamesAndTooLargeRestock() throws Exception {
        Long categoryId = catalog.createCategory("Books").id();
        Long productId = catalog.createProduct("Domain-Driven Design", categoryId, 5).id();

        mvc.perform(json("/api/categories", "{\"name\":\"%s\"}".formatted("c".repeat(101))))
                .andExpect(status().isBadRequest());
        mvc.perform(json("/api/products", "{\"name\":\"%s\",\"categoryId\":%d,\"initialStock\":1}"
                        .formatted("p".repeat(201), categoryId)))
                .andExpect(status().isBadRequest());
        mvc.perform(json("/api/products/" + productId + "/restock", "{\"quantity\":1000001}"))
                .andExpect(status().isBadRequest());

        assertThat(stockOf(productId)).isEqualTo(5);
    }

    private void expectBadOrder(String lines) throws Exception {
        mvc.perform(json("/api/orders", "{\"lines\":[%s]}".formatted(lines)).header("Idempotency-Key", "bad-order"))
                .andExpect(status().isBadRequest());
    }

    private static MockHttpServletRequestBuilder json(String path, String body) {
        return post(path).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder order(String key, Long productId, int quantity) {
        return post("/api/orders").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
                .content("{\"lines\":[{\"productId\":%d,\"quantity\":%d}]}".formatted(productId, quantity));
    }
}
