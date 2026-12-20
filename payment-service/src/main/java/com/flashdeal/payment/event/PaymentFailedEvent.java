package com.flashdeal.payment.event;

import java.time.Instant;

import com.flashdeal.payment.domain.Payment;

/** {@code payment.failed} 본문. order 가 받아 CANCELLED → 재고 복구 보상을 시작한다 (6단계) */
public record PaymentFailedEvent(String paymentId, Long orderId, Long dealId, Long userId, String reason,
		Instant failedAt) {

	public static PaymentFailedEvent of(Payment payment) {
		return new PaymentFailedEvent(payment.paymentId(), payment.orderId(), payment.dealId(), payment.userId(),
				payment.reason(), payment.processedAt());
	}
}
