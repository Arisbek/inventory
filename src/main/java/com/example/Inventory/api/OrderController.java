package com.example.Inventory.api;

import com.example.Inventory.api.Dtos.OrderLineRequest;
import com.example.Inventory.api.Dtos.OrderRequest;
import com.example.Inventory.api.Dtos.OrderResponse;
import com.example.Inventory.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@Valid @RequestBody OrderRequest request) {
        Map<Long, Integer> quantities = request.lines().stream()
                .collect(Collectors.toMap(OrderLineRequest::productId, OrderLineRequest::quantity, Integer::sum));
        return orders.placeOrder(quantities);
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id) {
        return orders.getOrder(id);
    }
}
