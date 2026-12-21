package io.github.arisbek.inventory.service;

import io.github.arisbek.inventory.domain.CustomerOrder;

import java.time.Instant;
import java.util.List;

public record OrderDetails(Long id, Instant createdAt, List<Line> lines) {
    public record Line(Long productId, int quantity) {
    }

    static OrderDetails of(CustomerOrder order) {
        return new OrderDetails(
                order.getId(),
                order.getCreatedAt(),
                order.getLines().stream()
                        .map(line -> new Line(line.getProduct().getId(), line.getQuantity()))
                        .toList());
    }
}
