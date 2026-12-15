package com.flashdeal.deal.app.deal.dto;

/**
 * 구매 성공. 3단계에는 주문이 없어서 orderId 가 없다 (4단계에서 추가).
 *
 * @param remainingStock 이 구매 직후 남은 재고. naive 전략에서는 음수가 나올 수 있다 = 초과 판매
 * @param boughtCount    이 사용자가 이 특가를 산 개수 (이번 구매 포함)
 */
public record PurchaseResponse(Long dealId, Long userId, long remainingStock, long boughtCount) {
}
