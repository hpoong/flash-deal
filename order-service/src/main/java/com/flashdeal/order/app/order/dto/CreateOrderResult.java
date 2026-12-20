package com.flashdeal.order.app.order.dto;

/**
 * @param created false 면 같은 Idempotency-Key 로 이미 만든 주문을 돌려준 것
 */
public record CreateOrderResult(OrderResponse order, boolean created) {
}
