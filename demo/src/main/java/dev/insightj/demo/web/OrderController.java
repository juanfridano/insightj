package dev.insightj.demo.web;

import dev.insightj.demo.repository.OrderRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.persistence.EntityManager;

import java.util.List;

@RestController
public class OrderController {
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final EntityManager entityManager;

    public OrderController(OrderRepository orderRepository, OrderMapper orderMapper, EntityManager entityManager) {
        this.orderRepository = orderRepository;
        this.orderMapper = orderMapper;
        this.entityManager = entityManager;
    }

    @GetMapping("/orders")
    @Transactional(readOnly = true)
    public ResponseEntity<List<OrderResponse>> orders(@RequestParam(name = "limit", defaultValue = "100") int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 250));
        entityManager.clear();
        List<OrderResponse> response = orderRepository.findByOrderByCreatedAtDesc(PageRequest.of(0, safeLimit)).stream()
                .map(orderMapper::toDto)
                .toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/orders-fixed")
    @Transactional(readOnly = true)
    public ResponseEntity<List<OrderResponse>> ordersFixed(@RequestParam(name = "limit", defaultValue = "100") int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 250));
        entityManager.clear();
        List<OrderResponse> response = orderRepository.findAllForFixedOrders().stream()
                .limit(safeLimit)
                .map(orderMapper::toDto)
                .toList();

        return ResponseEntity.ok(response);
    }
}
