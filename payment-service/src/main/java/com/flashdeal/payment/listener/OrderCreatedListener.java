package com.flashdeal.payment.listener;

import com.flashdeal.payment.app.payment.service.PaymentService;
import com.flashdeal.payment.config.PaymentConfig;
import com.flashdeal.payment.event.OrderCreatedMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * {@code order.created} 소비 → 결제.
 * ack 는 Spring 기본(AUTO) · 이 메서드가 정상으로 끝나면 ack, 예외면 큐로 되돌린다(requeue) → 다시 온다.
 * {@code --spring.rabbitmq.listener.simple.acknowledge-mode=none} 이면 받자마자 ack (RabbitMQ 9번 · 처리 중 죽으면 유실).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCreatedListener {

	private final PaymentService paymentService;

	@RabbitListener(queues = PaymentConfig.ORDER_CREATED_QUEUE, containerFactory = PaymentConfig.EVENT_LISTENER_FACTORY)
	public void onOrderCreated(OrderCreatedMessage message) {
		log.info("consume {} orderId={} amount={}", PaymentConfig.ORDER_CREATED, message.orderId(), message.amount());
		paymentService.pay(message);
	}
}
