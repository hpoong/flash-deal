package com.flashdeal.order.config;

import java.time.Clock;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 현재 시각(Clock) · 이벤트 교환기 선언 */
@Configuration
public class OrderConfig {

	/** 서비스 간 이벤트 교환기. routing key 로 받는 곳을 나눈다 (order.created · payment.* · order.cancelled) */
	public static final String EVENTS_EXCHANGE = "flashdeal.events";

	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}

	/**
	 * 교환기는 발행하는 쪽도 선언한다. 받는 쪽(payment)이 먼저 떠 있지 않아도 발행이 실패하지 않게.
	 * 묶인 큐가 없을 때 발행한 메시지는 버려진다 (payment 큐는 5단계에서 선언 · 바인딩한다).
	 */
	@Bean
	TopicExchange eventsExchange() {
		return new TopicExchange(EVENTS_EXCHANGE, true, false);
	}
}
