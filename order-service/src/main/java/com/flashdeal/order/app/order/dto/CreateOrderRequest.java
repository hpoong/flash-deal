package com.flashdeal.order.app.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/** 주문 생성 요청 (deal-service → order-service). amount 는 deal 이 계산한 결제 금액 = 특가 × 수량 */
public record CreateOrderRequest(
		@NotNull @Positive Long dealId,
		@NotNull @Positive Long userId,
		@NotNull @Positive Integer quantity,
		@NotNull @PositiveOrZero Long amount) {
}
