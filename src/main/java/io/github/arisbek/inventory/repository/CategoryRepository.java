package io.github.arisbek.inventory.repository;

import io.github.arisbek.inventory.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
}
