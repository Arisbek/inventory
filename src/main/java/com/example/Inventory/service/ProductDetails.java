package com.example.Inventory.service;

import com.example.Inventory.domain.Inventory;

public record ProductDetails(Long id, String name, Long categoryId, int stock) {
    static ProductDetails of(Inventory item) {
        return new ProductDetails(
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getProduct().getCategory().getId(),
                item.getStock());
    }
}
