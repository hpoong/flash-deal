package com.flashdeal.payment.mock;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Mock 결제 동작. 실험마다 실행 인자로 바꾼다 (예: {@code --payment.mock.failure-rate=0.3}).
 *
 * @param failureRate 결제 거절 비율 (0~1). 거절은 정상 처리다 → {@code payment.failed} 발행 · ack
 *                    (RabbitMQ 4번 · Saga 보상 / 6단계 완료 기준 30%)
 * @param errorRate   처리 중 예외 비율 (0~1). PG 장애 같은 일시 오류 → 리스너가 예외를 던져 메시지가 큐로 돌아간다
 *                    (RabbitMQ 3번 · 무한 재시도). 1 이면 같은 메시지가 영원히 돈다
 * @param delay       결제 한 건 처리 시간. 늘리면 큐가 쌓인다 (RabbitMQ 5번 · Consumer 지연)
 */
@ConfigurationProperties("payment.mock")
public record MockPaymentProperties(double failureRate, double errorRate, Duration delay) {

	public MockPaymentProperties {
		if (failureRate < 0 || failureRate > 1 || errorRate < 0 || errorRate > 1) {
			throw new IllegalArgumentException("payment.mock 비율은 0~1 이어야 한다 failureRate=" + failureRate
					+ " errorRate=" + errorRate);
		}
		if (delay == null || delay.isNegative()) {
			throw new IllegalArgumentException("payment.mock.delay 는 0 이상이어야 한다 delay=" + delay);
		}
	}
}
