package com.flashdeal.payment.event;

import java.time.Instant;

import com.flashdeal.payment.domain.Payment;

/** {@code payment.completed} 본문. order(PAID · 6단계) · 알림이 받는다 */
public record PaymentCompletedEvent(String paymentId, Long orderId, Long dealId, Long userId, long amount,
		Instant completedAt) {

	public static PaymentCompletedEvent of(Payment payment) {
		return new PaymentCompletedEvent(payment.paymentId(), payment.orderId(), payment.dealId(), payment.userId(),
				payment.amount(), payment.processedAt());
	}
}
