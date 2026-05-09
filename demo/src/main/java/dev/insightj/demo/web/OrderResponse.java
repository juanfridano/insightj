package dev.insightj.demo.web;

import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        String orderNumber,
        String customerName,
        Instant createdAt,
        String status,
        List<OrderItemResponse> items,
        long totalCents
) {
}
