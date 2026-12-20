package com.flashdeal.payment.mock;

/** Mock PG 일시 오류. 리스너 밖으로 던져져 메시지가 큐로 돌아간다 (RabbitMQ 3번) */
public class MockPaymentException extends RuntimeException {

	public MockPaymentException(String message) {
		super(message);
	}
}
