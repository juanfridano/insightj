package dev.insightj.demo.web;

public record OrderItemResponse(
        Long productId,
        String productName,
        int quantity,
        long unitPriceCents
) {
}
