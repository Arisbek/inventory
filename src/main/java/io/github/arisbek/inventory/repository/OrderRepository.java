package io.github.arisbek.inventory.repository;

import io.github.arisbek.inventory.domain.CustomerOrder;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    @EntityGraph(attributePaths = "lines")
    Optional<CustomerOrder> findWithLinesById(Long id);

    @EntityGraph(attributePaths = "lines")
    Optional<CustomerOrder> findWithLinesByIdempotencyKey(String idempotencyKey);
}
