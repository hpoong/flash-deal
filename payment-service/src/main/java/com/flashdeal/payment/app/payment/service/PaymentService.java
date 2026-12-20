package com.flashdeal.payment.app.payment.service;

import java.time.Clock;
import java.util.UUID;

import com.flashdeal.common.error.BusinessException;
import com.flashdeal.payment.app.payment.dto.PaymentResponse;
import com.flashdeal.payment.app.payment.error.PaymentErrorCode;
import com.flashdeal.payment.domain.Payment;
import com.flashdeal.payment.domain.PaymentStatus;
import com.flashdeal.payment.event.OrderCreatedMessage;
import com.flashdeal.payment.event.PaymentCompletedEvent;
import com.flashdeal.payment.event.PaymentEventPublisher;
import com.flashdeal.payment.event.PaymentFailedEvent;
import com.flashdeal.payment.mock.MockPaymentGateway;
import com.flashdeal.payment.repository.redis.PaymentStore;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 결제 = Mock PG 호출 → 결과 저장(Redis) → 결과 발행.
 * <p>
 * Before 그대로다.
 * <ul>
 *   <li>멱등키 없음 · 같은 주문 메시지가 두 번 오면 두 번 결제하고 두 번 발행한다 (RabbitMQ 2번)</li>
 *   <li>PG 오류 · 저장 · 발행 실패는 예외로 던진다 → 메시지가 큐로 돌아가 곧바로 다시 온다 (RabbitMQ 3번)</li>
 *   <li>저장과 발행 사이에 죽으면 결과는 저장됐는데 이벤트는 없다 → 주문이 PENDING 에 고착 (RabbitMQ 9번)</li>
 * </ul>
 * 처리 결과는 지표 {@code payment_processed_total{result}} 로 센다 (completed · failed · error).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

	private final MockPaymentGateway paymentGateway;
	private final PaymentStore paymentStore;
	private final PaymentEventPublisher eventPublisher;
	private final MeterRegistry meterRegistry;
	private final Clock clock;

	public void pay(OrderCreatedMessage order) {
		long attempts = paymentStore.countAttempt(order.orderId());
		if (attempts > 1) {
			// 막지 않는다. 중복 소비가 일어났다는 것만 남긴다 (After 에서 멱등키로 막는다)
			log.warn("duplicate payment processing orderId={} attempts={}", order.orderId(), attempts);
		}

		String declineReason;
		try {
			declineReason = paymentGateway.charge(order.orderId(), order.amount());
		} catch (RuntimeException e) {
			count("error");
			throw e;
		}

		PaymentStatus status = declineReason == null ? PaymentStatus.COMPLETED : PaymentStatus.FAILED;
		Payment payment = new Payment(UUID.randomUUID().toString(), order.orderId(), order.dealId(), order.userId(),
				order.amount(), status, declineReason, clock.instant());
		paymentStore.save(payment);

		if (status == PaymentStatus.COMPLETED) {
			log.info("payment completed orderId={} paymentId={} amount={}", order.orderId(), payment.paymentId(),
					order.amount());
			eventPublisher.publishCompleted(PaymentCompletedEvent.of(payment));
			count("completed");
		} else {
			log.info("payment failed orderId={} paymentId={} reason={}", order.orderId(), payment.paymentId(),
					declineReason);
			eventPublisher.publishFailed(PaymentFailedEvent.of(payment));
			count("failed");
		}
	}

	public PaymentResponse get(Long orderId) {
		Payment payment = paymentStore.find(orderId)
				.orElseThrow(() -> new BusinessException(PaymentErrorCode.PAYMENT_NOT_FOUND,
						"결제 결과가 없습니다. orderId=" + orderId));
		return PaymentResponse.of(payment, paymentStore.attempts(orderId));
	}

	private void count(String result) {
		meterRegistry.counter("payment.processed", "result", result).increment();
	}
}
