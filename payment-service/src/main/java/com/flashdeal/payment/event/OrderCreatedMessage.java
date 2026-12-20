package com.flashdeal.payment.event;

import java.time.Instant;

/**
 * {@code order.created} 본문 (order-service 의 OrderCreatedEvent 와 같은 모양).
 * 서비스끼리 클래스를 공유하지 않고 각자 필요한 모양으로 받는다. 모르는 필드가 와도 무시된다 (Jackson 3 기본).
 */
public record OrderCreatedMessage(Long orderId, Long dealId, Long userId, int quantity, long amount,
		Instant createdAt) {
}
