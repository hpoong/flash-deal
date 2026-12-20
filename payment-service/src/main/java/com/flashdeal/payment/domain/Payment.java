package com.flashdeal.payment.domain;

import java.time.Instant;

/**
 * 결제 결과 한 건. Redis 에 orderId 기준으로 저장한다.
 *
 * @param paymentId 결제마다 새로 만든다. 같은 주문이 두 번 처리되면(중복 소비) paymentId 가 둘 생기고 나중 것이 덮어쓴다
 * @param reason    거절 사유. 성공이면 null
 */
public record Payment(
		String paymentId,
		Long orderId,
		Long dealId,
		Long userId,
		long amount,
		PaymentStatus status,
		String reason,
		Instant processedAt) {
}
