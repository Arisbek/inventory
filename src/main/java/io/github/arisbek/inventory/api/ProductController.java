package io.github.arisbek.inventory.api;

import io.github.arisbek.inventory.api.Dtos.ProductRequest;
import io.github.arisbek.inventory.api.Dtos.RestockRequest;
import io.github.arisbek.inventory.service.CatalogService;
import io.github.arisbek.inventory.service.ProductDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final CatalogService catalog;

    public ProductController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<ProductDetails> list() {
        return catalog.listProducts();
    }

    @GetMapping("/{id}")
    public ProductDetails get(@PathVariable Long id) {
        return catalog.getProduct(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductDetails create(@Valid @RequestBody ProductRequest request) {
        return catalog.createProduct(request.name(), request.categoryId(), request.initialStock());
    }

    @PostMapping("/{id}/restock")
    public ProductDetails restock(@PathVariable Long id, @Valid @RequestBody RestockRequest request) {
        return catalog.restock(id, request.quantity());
    }
}
