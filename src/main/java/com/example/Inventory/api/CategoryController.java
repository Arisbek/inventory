package com.example.Inventory.api;

import com.example.Inventory.api.Dtos.CategoryRequest;
import com.example.Inventory.api.Dtos.CategoryResponse;
import com.example.Inventory.service.CatalogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    private final CatalogService catalog;

    public CategoryController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<CategoryResponse> list() {
        return catalog.listCategories();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request) {
        return catalog.createCategory(request.name());
    }
}
