package io.github.arisbek.inventory.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class Dtos {
    private Dtos() {
    }

    public record CategoryRequest(@NotBlank @Size(max = 100) String name) {
    }

    public record ProductRequest(@NotBlank @Size(max = 200) String name, @NotNull Long categoryId,
                                 @PositiveOrZero int initialStock) {
    }

    public record RestockRequest(@Positive @Max(1_000_000) int quantity) {
    }

    public record OrderLineRequest(@NotNull Long productId, @Positive @Max(1_000) int quantity) {
    }

    public record OrderRequest(@NotEmpty @Size(max = 100) List<@NotNull @Valid OrderLineRequest> lines) {
    }
}
