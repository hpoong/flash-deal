package com.flashdeal.deal.app.deal.dto;

/**
 * 구매 접수 (202). 주문은 PENDING 이고 결제는 비동기로 이어진다. 결과는 {@code GET /api/orders/{orderId}} 로 확인한다.
 *
 * @param orderId        order-service 주문 ID
 * @param orderStatus    주문 상태. 접수 직후라 PENDING
 * @param remainingStock 이 구매 직후 남은 재고. naive 전략에서는 음수가 나올 수 있다 = 초과 판매
 * @param boughtCount    이 사용자가 이 특가를 산 개수 (이번 구매 포함)
 */
public record PurchaseResponse(
		Long dealId,
		Long userId,
		Long orderId,
		String orderStatus,
		long remainingStock,
		long boughtCount) {
}
