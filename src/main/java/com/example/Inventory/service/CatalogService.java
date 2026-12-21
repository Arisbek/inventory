package com.example.Inventory.service;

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
    public CategoryDetails createCategory(String name) {
        return CategoryDetails.of(categories.saveAndFlush(new Category(name)));
    }

    @Transactional(readOnly = true)
    public List<CategoryDetails> listCategories() {
        return categories.findAll().stream().map(CategoryDetails::of).toList();
    }

    @Transactional
    public ProductDetails createProduct(String name, Long categoryId, int initialStock) {
        Category category = categories.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Category " + categoryId + " not found"));
        Product product = products.save(new Product(name, category));
        return ProductDetails.of(inventory.save(new Inventory(product, initialStock)));
    }

    @Transactional(readOnly = true)
    public List<ProductDetails> listProducts() {
        return inventory.findAllWithProduct().stream().map(ProductDetails::of).toList();
    }

    @Transactional(readOnly = true)
    public ProductDetails getProduct(Long productId) {
        return inventory.findByProductId(productId)
                .map(ProductDetails::of)
                .orElseThrow(() -> new NotFoundException("Product " + productId + " not found"));
    }

    @Transactional
    public ProductDetails restock(Long productId, int quantity) {
        Inventory item = inventory.lockByProductId(productId)
                .orElseThrow(() -> new NotFoundException("Product " + productId + " not found"));
        item.add(quantity);
        return ProductDetails.of(item);
    }
}
