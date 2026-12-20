package com.flashdeal.payment.repository.redis;

import java.util.Optional;

import com.flashdeal.payment.domain.Payment;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * 결제 결과 저장 · 조회. 키 {@code payment:<orderId>} = 결제 JSON.
 * <p>
 * 그냥 SET 으로 덮어쓴다. 같은 주문을 두 번 처리해도 막지 않는다 (Before · 멱등키 없음 · RabbitMQ 2번).
 * 처리 횟수는 {@code payment:attempts:<orderId>} 로 센다 — 1 보다 크면 중복 소비.
 */
@Component
@RequiredArgsConstructor
public class PaymentStore {

	private final StringRedisTemplate redis;
	private final JsonMapper jsonMapper;

	public void save(Payment payment) {
		redis.opsForValue().set(key(payment.orderId()), jsonMapper.writeValueAsString(payment));
	}

	public Optional<Payment> find(Long orderId) {
		String value = redis.opsForValue().get(key(orderId));
		return value != null ? Optional.of(jsonMapper.readValue(value, Payment.class)) : Optional.empty();
	}

	/** 이 주문을 처리한 횟수 +1. 결과를 돌려준다 */
	public long countAttempt(Long orderId) {
		Long attempts = redis.opsForValue().increment(attemptsKey(orderId));
		return attempts != null ? attempts : 0;
	}

	public long attempts(Long orderId) {
		String value = redis.opsForValue().get(attemptsKey(orderId));
		return value != null ? Long.parseLong(value) : 0;
	}

	private static String key(Long orderId) {
		return "payment:" + orderId;
	}

	private static String attemptsKey(Long orderId) {
		return "payment:attempts:" + orderId;
	}
}
