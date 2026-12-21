package io.github.arisbek.inventory.service;

import io.github.arisbek.inventory.domain.Category;

public record CategoryDetails(Long id, String name) {
    static CategoryDetails of(Category category) {
        return new CategoryDetails(category.getId(), category.getName());
    }
}
