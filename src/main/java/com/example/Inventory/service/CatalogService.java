package com.example.Inventory.service;

import com.example.Inventory.api.Dtos.CategoryResponse;
import com.example.Inventory.api.Dtos.ProductResponse;
import com.example.Inventory.domain.Category;
import com.example.Inventory.domain.Inventory;
import com.example.Inventory.domain.Product;
import com.example.Inventory.repository.CategoryRepository;
import com.example.Inventory.repository.InventoryRepository;
import com.example.Inventory.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CatalogService {
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final InventoryRepository inventory;

    public CatalogService(CategoryRepository categories, ProductRepository products, InventoryRepository inventory) {
        this.categories = categories;
        this.products = products;
        this.inventory = inventory;
    }

    @Transactional
    public CategoryResponse createCategory(String name) {
        return CategoryResponse.of(categories.saveAndFlush(new Category(name)));
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        return categories.findAll().stream().map(CategoryResponse::of).toList();
    }

    @Transactional
    public ProductResponse createProduct(String name, Long categoryId, int initialStock) {
        Category category = categories.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Category " + categoryId + " not found"));
        Product product = products.save(new Product(name, category));
        return ProductResponse.of(inventory.save(new Inventory(product, initialStock)));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listProducts() {
        return inventory.findAllWithProduct().stream().map(ProductResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long productId) {
        return inventory.findByProductId(productId)
                .map(ProductResponse::of)
                .orElseThrow(() -> new NotFoundException("Product " + productId + " not found"));
    }

    @Transactional
    public ProductResponse restock(Long productId, int quantity) {
        Inventory item = inventory.lockByProductId(productId)
                .orElseThrow(() -> new NotFoundException("Product " + productId + " not found"));
        item.add(quantity);
        return ProductResponse.of(item);
    }
}
