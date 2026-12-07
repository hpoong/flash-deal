package com.flashdeal.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** MQ 구간 trace 전파 확인용. order-service 가 보낸 메시지의 traceId 를 이어받아 로그에 찍는다. */
@Slf4j
@Component
public class TracePingListener {

	@RabbitListener(queuesToDeclare = @Queue(value = "trace.ping", durable = "false"))
	public void onPing(String message) {
		log.info("consume trace.ping: {}", message);
	}
}
