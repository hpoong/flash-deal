package com.flashdeal.order.app.order.error;

import com.flashdeal.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

/** order-service 업무 에러. 응답 error.code 로 나가고 k6 가 원인별로 센다 */
public enum OrderErrorCode implements ErrorCode {

	ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "Order not found");

	private final HttpStatus status;
	private final String title;

	OrderErrorCode(HttpStatus status, String title) {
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
