package com.flashdeal.order.app.order.dto;

import java.time.Instant;

import com.flashdeal.order.domain.Order;
import com.flashdeal.order.domain.OrderStatus;

public record OrderResponse(
		Long id,
		Long dealId,
		Long userId,
		int quantity,
		long amount,
		OrderStatus status,
		Instant createdAt,
		Instant updatedAt) {

	public static OrderResponse of(Order order) {
		return new OrderResponse(order.getId(), order.getDealId(), order.getUserId(), order.getQuantity(),
				order.getAmount(), order.getStatus(), order.getCreatedAt(), order.getUpdatedAt());
	}
}
