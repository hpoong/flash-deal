package com.flashdeal.deal.client.order;

/**
 * order-service {@code GET /internal/orders/stats} 응답.
 *
 * @param active 재고를 차지하고 있는 주문 수 = PENDING + PAID
 */
public record OrderStats(Long dealId, long total, long pending, long paid, long cancelled, long active) {
}
