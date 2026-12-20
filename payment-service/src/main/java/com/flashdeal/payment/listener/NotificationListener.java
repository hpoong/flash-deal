package com.flashdeal.payment.listener;

import com.flashdeal.payment.config.PaymentConfig;
import com.flashdeal.payment.event.PaymentCompletedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 결제 완료 알림 (Mock). 실제로 보내지 않고 로그 한 줄만 남긴다.
 * 결제 로그와 같은 traceId 로 찍혀야 한다 (발행 → 소비에서 traceparent 가 이어진다 · config/common.yml).
 * 중복 소비가 일어나면 같은 주문에 알림이 두 번 찍힌다 — 사용자가 바로 알아채는 피해다 (RabbitMQ 2번).
 */
@Slf4j
@Component
public class NotificationListener {

	@RabbitListener(queues = PaymentConfig.NOTIFICATION_QUEUE, containerFactory = PaymentConfig.EVENT_LISTENER_FACTORY)
	public void onPaymentCompleted(PaymentCompletedEvent event) {
		log.info("notify userId={} — 주문 {} 결제 완료 ({}원) paymentId={}", event.userId(), event.orderId(), event.amount(),
				event.paymentId());
	}
}
