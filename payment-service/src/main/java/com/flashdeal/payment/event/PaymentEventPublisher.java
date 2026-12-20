package com.flashdeal.payment.event;

import com.flashdeal.payment.config.PaymentConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * 결제 결과 발행. Publisher Confirm 없음 (Before).
 * 발행이 실패하면 예외를 그대로 던진다 → 리스너 실패 → order.created 가 큐로 돌아가 결제를 다시 한다 (중복 결제 위험 · RabbitMQ 2번).
 * JSON 변환기는 여기서만 쓴다 (PaymentConfig 의 eventListenerContainerFactory 설명 참고).
 */
@Slf4j
@Component
public class PaymentEventPublisher {

	private final RabbitTemplate rabbitTemplate;
	private final MessageConverter converter;

	public PaymentEventPublisher(RabbitTemplate rabbitTemplate, JsonMapper jsonMapper) {
		this.rabbitTemplate = rabbitTemplate;
		this.converter = new JacksonJsonMessageConverter(jsonMapper);
	}

	public void publishCompleted(PaymentCompletedEvent event) {
		publish(PaymentConfig.PAYMENT_COMPLETED, event, event.orderId());
	}

	public void publishFailed(PaymentFailedEvent event) {
		publish(PaymentConfig.PAYMENT_FAILED, event, event.orderId());
	}

	private void publish(String routingKey, Object event, Long orderId) {
		rabbitTemplate.send(PaymentConfig.EVENTS_EXCHANGE, routingKey, converter.toMessage(event, new MessageProperties()));
		log.info("published {} orderId={}", routingKey, orderId);
	}
}
