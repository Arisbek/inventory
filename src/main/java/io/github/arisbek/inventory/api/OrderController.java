package io.github.arisbek.inventory.api;

import io.github.arisbek.inventory.api.Dtos.OrderLineRequest;
import io.github.arisbek.inventory.api.Dtos.OrderRequest;
import io.github.arisbek.inventory.service.OrderDetails;
import io.github.arisbek.inventory.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
    public OrderDetails place(@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey,
                              @Valid @RequestBody OrderRequest request) {
        Map<Long, Integer> quantities = request.lines().stream()
                .collect(Collectors.toMap(OrderLineRequest::productId, OrderLineRequest::quantity, Integer::sum));
        return orders.placeOrder(idempotencyKey, quantities);
    }

    @GetMapping("/{id}")
    public OrderDetails get(@PathVariable Long id) {
        return orders.getOrder(id);
    }
}
