package com.example.Inventory.api;

import com.example.Inventory.domain.Category;
import com.example.Inventory.domain.CustomerOrder;
import com.example.Inventory.domain.Inventory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class Dtos {
    private Dtos() {
    }

    public record CategoryRequest(@NotBlank @Size(max = 100) String name) {
    }

    public record CategoryResponse(Long id, String name) {
        public static CategoryResponse of(Category category) {
            return new CategoryResponse(category.getId(), category.getName());
        }
    }

    public record ProductRequest(@NotBlank @Size(max = 200) String name, @NotNull Long categoryId,
                                 @PositiveOrZero int initialStock) {
    }

    public record RestockRequest(@Positive @Max(1_000_000) int quantity) {
    }

    public record ProductResponse(Long id, String name, Long categoryId, int stock) {
        public static ProductResponse of(Inventory item) {
            return new ProductResponse(
                    item.getProduct().getId(),
                    item.getProduct().getName(),
                    item.getProduct().getCategory().getId(),
                    item.getStock());
        }
    }

    public record OrderLineRequest(@NotNull Long productId, @Positive @Max(1_000) int quantity) {
    }

    public record OrderRequest(@NotEmpty @Size(max = 100) List<@NotNull @Valid OrderLineRequest> lines) {
    }

    public record OrderLineResponse(Long productId, int quantity) {
    }

    public record OrderResponse(Long id, Instant createdAt, List<OrderLineResponse> lines) {
        public static OrderResponse of(CustomerOrder order) {
            return new OrderResponse(
                    order.getId(),
                    order.getCreatedAt(),
                    order.getLines().stream()
                            .map(line -> new OrderLineResponse(line.getProduct().getId(), line.getQuantity()))
                            .toList());
        }
    }
}
