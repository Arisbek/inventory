package com.example.Inventory;

import com.example.Inventory.domain.Inventory;
import com.example.Inventory.repository.InventoryRepository;
import com.example.Inventory.repository.OrderRepository;
import com.example.Inventory.service.CatalogService;
import com.example.Inventory.service.InsufficientStockException;
import com.example.Inventory.service.OrderService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderServiceTest extends IntegrationTest {

    @Autowired
    CatalogService catalog;

    @Autowired
    OrderService orders;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    EntityManager entityManager;

    @Autowired
    TransactionTemplate transaction;

    Long categoryId;

    @BeforeEach
    void setUp() {
        categoryId = catalog.createCategory("Electronics").id();
    }

    @Test
    void concurrentOrdersNeverOversell() throws Exception {
        Long productId = catalog.createProduct("Headphones", categoryId, 50).id();

        List<Boolean> results = runConcurrently(100, i -> orders.placeOrder(Map.of(productId, 1)));

        assertThat(results).filteredOn(ok -> ok).hasSize(50);
        assertThat(results).filteredOn(ok -> !ok).hasSize(50);
        assertThat(stockOf(productId)).isZero();
        assertThat(jdbc.queryForObject("SELECT COALESCE(SUM(quantity), 0) FROM order_lines", Integer.class)).isEqualTo(50);
    }

    @Test
    void sameOrdersWithoutLocksOversell() throws Exception {
        Long productId = catalog.createProduct("Headphones", categoryId, 50).id();
        OrderService unlockedOrders = new OrderService(inventoryWithoutLocks(), orderRepository);

        List<Boolean> results = runConcurrently(100, i ->
                transaction.executeWithoutResult(status -> unlockedOrders.placeOrder(Map.of(productId, 1))));

        assertThat(results).filteredOn(ok -> ok).hasSizeGreaterThan(50);
        assertThat(jdbc.queryForObject("SELECT SUM(quantity) FROM order_lines", Integer.class)).isGreaterThan(50);
        assertThat(stockOf(productId)).isNotNegative();
    }

    @Test
    void ordersLockingProductsInOppositeOrderDoNotDeadlock() throws Exception {
        Long a = catalog.createProduct("Keyboard", categoryId, 1000).id();
        Long b = catalog.createProduct("Mouse", categoryId, 1000).id();

        List<Boolean> results = runConcurrently(100, i -> orders.placeOrder(
                i % 2 == 0 ? oneOfEach(a, b) : oneOfEach(b, a)));

        assertThat(results).containsOnly(true);
        assertThat(stockOf(a)).isEqualTo(900);
        assertThat(stockOf(b)).isEqualTo(900);
    }

    @Test
    void orderIsAllOrNothing() {
        Long a = catalog.createProduct("Monitor", categoryId, 5).id();
        Long b = catalog.createProduct("Cable", categoryId, 1).id();

        assertThatThrownBy(() -> orders.placeOrder(Map.of(a, 2, b, 2)))
                .isInstanceOf(InsufficientStockException.class);

        assertThat(stockOf(a)).isEqualTo(5);
        assertThat(stockOf(b)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM orders", Integer.class)).isZero();
    }

    @Test
    void restockAddsToCurrentStock() throws Exception {
        Long productId = catalog.createProduct("Webcam", categoryId, 0).id();

        runConcurrently(20, i -> catalog.restock(productId, 5));

        assertThat(stockOf(productId)).isEqualTo(100);
    }

    private InventoryRepository inventoryWithoutLocks() {
        CountDownLatch twoOrdersHaveRead = new CountDownLatch(2);
        InventoryRepository unlocked = mock(InventoryRepository.class);
        when(unlocked.lockAllByProductIds(anyCollection())).thenAnswer(call -> {
            List<Inventory> items = entityManager
                    .createQuery("select i from Inventory i where i.product.id in :ids order by i.product.id", Inventory.class)
                    .setParameter("ids", call.getArgument(0))
                    .getResultList();
            twoOrdersHaveRead.countDown();
            assertThat(twoOrdersHaveRead.await(10, TimeUnit.SECONDS)).isTrue();
            return items;
        });
        return unlocked;
    }

    private static Map<Long, Integer> oneOfEach(Long first, Long second) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        quantities.put(first, 1);
        quantities.put(second, 1);
        return quantities;
    }

    interface Task {
        void run(int index);
    }

    private List<Boolean> runConcurrently(int threads, Task task) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            int index = i;
            futures.add(executor.submit(() -> {
                start.await();
                try {
                    task.run(index);
                    return true;
                } catch (InsufficientStockException e) {
                    return false;
                }
            }));
        }
        start.countDown();
        List<Boolean> results = new ArrayList<>();
        for (Future<Boolean> future : futures) {
            results.add(future.get());
        }
        executor.shutdown();
        return results;
    }
}
