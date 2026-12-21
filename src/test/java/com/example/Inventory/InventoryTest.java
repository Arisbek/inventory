package com.example.Inventory;

import com.example.Inventory.domain.Category;
import com.example.Inventory.domain.InsufficientStockException;
import com.example.Inventory.domain.Inventory;
import com.example.Inventory.domain.Product;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InventoryTest {

    @Test
    void cannotTakeMoreThanInStock() {
        Inventory item = new Inventory(new Product("Mug", new Category("Kitchen")), 3);

        assertThatThrownBy(() -> item.take(4)).isInstanceOf(InsufficientStockException.class);
        assertThat(item.getStock()).isEqualTo(3);

        item.take(3);
        assertThat(item.getStock()).isZero();
    }
}
