package com.example.Inventory.service;

import com.example.Inventory.api.Dtos.OrderResponse;
import com.example.Inventory.domain.CustomerOrder;
import com.example.Inventory.domain.Inventory;
import com.example.Inventory.domain.OrderLine;
import com.example.Inventory.repository.InventoryRepository;
import com.example.Inventory.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class OrderService {
    private final InventoryRepository inventory;
    private final OrderRepository orders;

    public OrderService(InventoryRepository inventory, OrderRepository orders) {
        this.inventory = inventory;
        this.orders = orders;
    }

    @Transactional
    public OrderResponse placeOrder(String idempotencyKey, Map<Long, Integer> quantities) {
        SortedMap<Long, Integer> requested = new TreeMap<>(quantities);
        List<Inventory> items = inventory.lockAllByProductIds(requested.keySet());

        Optional<CustomerOrder> existing = orders.findWithLinesByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return replay(existing.get(), requested);
        }

        if (items.size() != requested.size()) {
            throw new NotFoundException("One or more products not found");
        }

        CustomerOrder order = new CustomerOrder(idempotencyKey);
        for (Inventory item : items) {
            Long productId = item.getProduct().getId();
            int quantity = requested.get(productId);
            if (item.getStock() < quantity) {
                throw new InsufficientStockException(productId, quantity, item.getStock());
            }
            item.take(quantity);
            order.addLine(item.getProduct(), quantity);
        }
        return OrderResponse.of(orders.save(order));
    }

    private OrderResponse replay(CustomerOrder existing, Map<Long, Integer> requested) {
        Map<Long, Integer> original = existing.getLines().stream()
                .collect(Collectors.toMap(line -> line.getProduct().getId(), OrderLine::getQuantity));
        if (!original.equals(requested)) {
            throw new IdempotencyKeyReusedException(existing.getIdempotencyKey());
        }
        return OrderResponse.of(existing);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        return orders.findWithLinesById(id)
                .map(OrderResponse::of)
                .orElseThrow(() -> new NotFoundException("Order " + id + " not found"));
    }
}
