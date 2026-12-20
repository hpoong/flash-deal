package com.flashdeal.payment.app.payment.error;

import com.flashdeal.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

/** payment-service 업무 에러 */
public enum PaymentErrorCode implements ErrorCode {

	/** 결과가 없다 = 아직 처리 전 · 처리 중 · 메시지를 못 받음 (RabbitMQ 9번 Saga 타임아웃이 이 응답으로 판단한다) */
	PAYMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Payment not found");

	private final HttpStatus status;
	private final String title;

	PaymentErrorCode(HttpStatus status, String title) {
		this.status = status;
		this.title = title;
	}

	@Override
	public HttpStatus status() {
		return status;
	}

	@Override
	public String title() {
		return title;
	}
}
