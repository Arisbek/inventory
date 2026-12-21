package com.example.Inventory.service;

import com.example.Inventory.domain.Category;

public record CategoryDetails(Long id, String name) {
    static CategoryDetails of(Category category) {
        return new CategoryDetails(category.getId(), category.getName());
    }
}
