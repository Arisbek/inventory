package com.example.Inventory.service;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(Long productId, int requested, int available) {
        super("Product " + productId + ": requested " + requested + ", available " + available);
    }
}
