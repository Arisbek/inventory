package com.example.Inventory;

import com.example.Inventory.service.CatalogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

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

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"productId\":%d,\"quantity\":2}]}".formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lines[0].quantity").value(2));

        mvc.perform(get("/api/products/{id}", productId))
                .andExpect(jsonPath("$.stock").value(1));

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"productId\":%d,\"quantity\":2}]}".formatted(productId)))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"productId\":%d,\"quantity\":0}]}".formatted(productId)))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"productId\":999,\"quantity\":1}]}"))
                .andExpect(status().isNotFound());
    }
}
