package com.flashdeal.payment.app.payment.dto;

import java.time.Instant;

import com.flashdeal.payment.domain.Payment;
import com.flashdeal.payment.domain.PaymentStatus;

/**
 * 결제 조회 응답.
 *
 * @param attempts 이 주문을 처리한 횟수. 1 보다 크면 같은 주문 메시지를 여러 번 처리한 것 (중복 소비 · 재전달)
 */
public record PaymentResponse(
		String paymentId,
		Long orderId,
		Long dealId,
		Long userId,
		long amount,
		PaymentStatus status,
		String reason,
		Instant processedAt,
		long attempts) {

	public static PaymentResponse of(Payment payment, long attempts) {
		return new PaymentResponse(payment.paymentId(), payment.orderId(), payment.dealId(), payment.userId(),
				payment.amount(), payment.status(), payment.reason(), payment.processedAt(), attempts);
	}
}
