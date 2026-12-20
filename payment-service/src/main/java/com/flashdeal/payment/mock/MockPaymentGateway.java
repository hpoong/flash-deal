package com.flashdeal.payment.mock;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 가짜 PG(결제 대행사). 실제 돈은 오가지 않는다. 지연 · 거절 · 오류를 설정값으로 만든다.
 */
@Component
@RequiredArgsConstructor
public class MockPaymentGateway {

	private final MockPaymentProperties properties;

	/**
	 * 결제를 요청한다. delay 만큼 기다린 뒤 결과를 돌려준다.
	 *
	 * @return 거절 사유. 승인이면 null
	 * @throws MockPaymentException errorRate 확률로 (PG 일시 오류)
	 */
	public String charge(Long orderId, long amount) {
		sleep(properties.delay());
		ThreadLocalRandom random = ThreadLocalRandom.current();
		if (random.nextDouble() < properties.errorRate()) {
			throw new MockPaymentException("PG 일시 오류 orderId=" + orderId);
		}
		if (random.nextDouble() < properties.failureRate()) {
			return "CARD_DECLINED";
		}
		return null;
	}

	private static void sleep(Duration delay) {
		if (delay.isZero()) {
			return;
		}
		try {
			Thread.sleep(delay);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new MockPaymentException("결제 대기 중 중단됨");
		}
	}
}
