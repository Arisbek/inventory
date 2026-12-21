package io.github.arisbek.inventory.repository;

import io.github.arisbek.inventory.domain.Inventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    @Query("select i from Inventory i join fetch i.product order by i.product.id")
    List<Inventory> findAllWithProduct();

    @Query("select i from Inventory i join fetch i.product where i.product.id = :productId")
    Optional<Inventory> findByProductId(@Param("productId") Long productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventory i where i.product.id = :productId")
    Optional<Inventory> lockByProductId(@Param("productId") Long productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventory i where i.product.id in :productIds order by i.product.id")
    List<Inventory> lockAllByProductIds(@Param("productIds") Collection<Long> productIds);
}
