package com.flashdeal.order.event;

import com.flashdeal.order.config.OrderConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Before · DB 커밋 뒤 RabbitMQ 로 바로 발행한다. Publisher Confirm 도 없다.
 * <ul>
 *   <li>커밋과 발행 사이에 서버가 죽으면 메시지가 사라진다</li>
 *   <li>브로커가 끊겨 발행이 실패하면 로그만 남고 사라진다 (주문은 PENDING 으로 남는다)</li>
 * </ul>
 * 이 구간을 Outbox 테이블 + relay 발행기로 바꾸는 것이 RabbitMQ 1번(메시지 유실) 실험이다.
 * <p>
 * JSON 변환기는 이 발행기 안에서만 쓴다. RabbitTemplate 전역 변환기로 등록하면 문자열을 보내는 trace.ping 확인도 JSON 으로 바뀐다.
 */
@Slf4j
@Component
public class OrderEventPublisher {

	static final String ORDER_CREATED = "order.created";

	private final RabbitTemplate rabbitTemplate;
	private final MessageConverter converter;

	public OrderEventPublisher(RabbitTemplate rabbitTemplate, JsonMapper jsonMapper) {
		this.rabbitTemplate = rabbitTemplate;
		this.converter = new JacksonJsonMessageConverter(jsonMapper);
	}

	/** 실패해도 예외를 던지지 않는다. 주문은 이미 커밋됐고, 여기서 던지면 deal 이 재고를 되돌려 주문만 남는다 */
	public void publishCreated(OrderCreatedEvent event) {
		try {
			Message message = converter.toMessage(event, new MessageProperties());
			rabbitTemplate.send(OrderConfig.EVENTS_EXCHANGE, ORDER_CREATED, message);
			log.info("published {} orderId={}", ORDER_CREATED, event.orderId());
		} catch (RuntimeException e) {
			log.error("publish failed — message lost {} orderId={} cause={}", ORDER_CREATED, event.orderId(),
					e.toString());
		}
	}
}
