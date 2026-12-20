package com.flashdeal.order.event;

import java.time.Instant;

import com.flashdeal.order.domain.Order;

/** {@code order.created} 메시지 본문. payment-service 가 받아 결제한다 (5단계) */
public record OrderCreatedEvent(Long orderId, Long dealId, Long userId, int quantity, long amount, Instant createdAt) {

	public static OrderCreatedEvent of(Order order) {
		return new OrderCreatedEvent(order.getId(), order.getDealId(), order.getUserId(), order.getQuantity(),
				order.getAmount(), order.getCreatedAt());
	}
}
