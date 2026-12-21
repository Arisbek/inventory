package io.github.arisbek.inventory.repository;

import io.github.arisbek.inventory.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
