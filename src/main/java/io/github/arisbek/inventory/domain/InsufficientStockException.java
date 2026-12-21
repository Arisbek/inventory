package io.github.arisbek.inventory.domain;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(Long productId, int requested, int available) {
        super("Product " + productId + ": requested " + requested + ", available " + available);
    }
}
