package io.github.arisbek.inventory.service;

import io.github.arisbek.inventory.domain.Inventory;

public record ProductDetails(Long id, String name, Long categoryId, int stock) {
    static ProductDetails of(Inventory item) {
        return new ProductDetails(
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getProduct().getCategory().getId(),
                item.getStock());
    }
}
