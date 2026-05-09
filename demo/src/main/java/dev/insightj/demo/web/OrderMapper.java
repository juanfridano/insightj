package dev.insightj.demo.web;

import dev.insightj.demo.domain.CustomerOrder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderMapper {
    public OrderResponse toDto(CustomerOrder order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getProduct().getId(),
                        item.getProduct().getName(),
                        item.getQuantity(),
                        item.getUnitPriceCents()
                ))
                .toList();

        long totalCents = items.stream()
                .mapToLong(item -> item.quantity() * item.unitPriceCents())
                .sum();

        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomer().getName(),
                order.getCreatedAt(),
                order.getStatus().name(),
                items,
                totalCents
        );
    }
}
