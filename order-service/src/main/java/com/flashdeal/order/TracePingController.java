package com.flashdeal.order;

import com.flashdeal.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * MQ 구간 trace 전파 확인용. 이 요청의 traceId 가 payment-service 소비 로그에도 같은 값으로 찍혀야 한다.
 * 실제 주문 흐름(Outbox → RabbitMQ)과는 별개의 확인 전용 큐를 쓴다.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class TracePingController {

	static final String TRACE_PING_QUEUE = "trace.ping";

	private final RabbitTemplate rabbitTemplate;

	@GetMapping("/api/orders/ping/mq")
	public ApiResponse<String> pingMq() {
		log.info("publish {}", TRACE_PING_QUEUE);
		rabbitTemplate.convertAndSend(TRACE_PING_QUEUE, "ping");
		return ApiResponse.ok("order-service published to " + TRACE_PING_QUEUE);
	}

	/** 확인용이라 durable 하지 않게 둔다. payment-service 리스너 선언과 속성이 같아야 한다. */
	@Bean
	Queue tracePingQueue() {
		return new Queue(TRACE_PING_QUEUE, false);
	}
}
