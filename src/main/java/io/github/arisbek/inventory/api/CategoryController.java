package io.github.arisbek.inventory.api;

import io.github.arisbek.inventory.api.Dtos.CategoryRequest;
import io.github.arisbek.inventory.service.CatalogService;
import io.github.arisbek.inventory.service.CategoryDetails;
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
    public List<CategoryDetails> list() {
        return catalog.listCategories();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryDetails create(@Valid @RequestBody CategoryRequest request) {
        return catalog.createCategory(request.name());
    }
}
