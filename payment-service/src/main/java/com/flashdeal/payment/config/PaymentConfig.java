package com.flashdeal.payment.config;

import java.time.Clock;

import com.flashdeal.payment.mock.MockPaymentProperties;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.boot.amqp.autoconfigure.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

/**
 * 교환기 · 큐 · 바인딩 선언. 앱이 RabbitMQ 에 연결될 때 RabbitAdmin 이 없으면 만든다 (있으면 속성이 같아야 한다).
 * <p>
 * 기본값 그대로 둔다 (Before) — 재시도 큐 · DLQ 없음 · prefetch 250 · consumer 1개 · ack 는 Spring 기본(AUTO: 리스너가 끝나면 ack).
 * 리스너가 예외를 던지면 메시지는 큐로 돌아가 곧바로 다시 온다 = 무한 재시도 (RabbitMQ 3번).
 */
@Configuration
@EnableConfigurationProperties(MockPaymentProperties.class)
public class PaymentConfig {

	/** 서비스 간 이벤트 교환기. order-service 와 같은 이름 · 속성으로 선언한다 */
	public static final String EVENTS_EXCHANGE = "flashdeal.events";

	public static final String ORDER_CREATED_QUEUE = "payment.order-created";
	public static final String NOTIFICATION_QUEUE = "payment.notification";

	public static final String ORDER_CREATED = "order.created";
	public static final String PAYMENT_COMPLETED = "payment.completed";
	public static final String PAYMENT_FAILED = "payment.failed";

	/** 이벤트(JSON) 리스너는 {@code containerFactory = EVENT_LISTENER_FACTORY} 로 지정한다 */
	public static final String EVENT_LISTENER_FACTORY = "eventListenerContainerFactory";

	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}

	@Bean
	TopicExchange eventsExchange() {
		return new TopicExchange(EVENTS_EXCHANGE, true, false);
	}

	/** 결제할 주문. durable 이라 브로커가 재시작돼도 큐와 (persistent) 메시지가 남는다 */
	@Bean
	Queue orderCreatedQueue() {
		return new Queue(ORDER_CREATED_QUEUE, true);
	}

	@Bean
	Binding orderCreatedBinding(Queue orderCreatedQueue, TopicExchange eventsExchange) {
		return BindingBuilder.bind(orderCreatedQueue).to(eventsExchange).with(ORDER_CREATED);
	}

	/** 결제 완료 알림. 같은 payment.completed 를 order(order.payment-result · 6단계)도 따로 받는다 */
	@Bean
	Queue notificationQueue() {
		return new Queue(NOTIFICATION_QUEUE, true);
	}

	@Bean
	Binding notificationBinding(Queue notificationQueue, TopicExchange eventsExchange) {
		return BindingBuilder.bind(notificationQueue).to(eventsExchange).with(PAYMENT_COMPLETED);
	}

	/**
	 * 이벤트(JSON) 리스너용 컨테이너 팩토리. Boot 의 configurer 로 만들어 spring.rabbitmq.listener.simple.* 설정
	 * (ack 방식 · prefetch · observation 등)을 기본 팩토리와 똑같이 받고, 변환기만 JSON 으로 바꾼다.
	 * <p>
	 * 변환기를 빈으로 등록하지 않는 이유 · MessageConverter 빈이 하나 있으면 Boot 가 RabbitTemplate 과 기본 리스너의 전역 변환기로 쓴다.
	 * 그러면 문자열을 주고받는 trace.ping 확인이 JSON 변환기를 타게 된다.
	 */
	@Bean(EVENT_LISTENER_FACTORY)
	SimpleRabbitListenerContainerFactory eventListenerContainerFactory(
			SimpleRabbitListenerContainerFactoryConfigurer configurer, ConnectionFactory connectionFactory,
			JsonMapper jsonMapper) {
		SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
		configurer.configure(factory, connectionFactory);
		factory.setMessageConverter(new JacksonJsonMessageConverter(jsonMapper));
		return factory;
	}
}
