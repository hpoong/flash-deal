package com.flashdeal.deal.client.order;

/** order-service {@code POST /internal/orders} 본문 */
public record CreateOrderRequest(Long dealId, Long userId, int quantity, long amount) {
}
