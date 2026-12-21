package io.github.arisbek.inventory.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "inventory")
public class Inventory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false)
    private int stock;

    protected Inventory() {
    }

    public Inventory(Product product, int stock) {
        this.product = product;
        this.stock = stock;
    }

    public Product getProduct() {
        return product;
    }

    public int getStock() {
        return stock;
    }

    public void add(int quantity) {
        requirePositive(quantity);
        stock += quantity;
    }

    public void take(int quantity) {
        requirePositive(quantity);
        if (stock < quantity) {
            throw new InsufficientStockException(product.getId(), quantity, stock);
        }
        stock -= quantity;
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive: " + quantity);
        }
    }
}
