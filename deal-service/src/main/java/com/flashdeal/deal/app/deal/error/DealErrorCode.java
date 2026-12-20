package com.flashdeal.deal.app.deal.error;

import com.flashdeal.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

/** deal-service 업무 에러. 응답 error.code 로 나가고 k6 가 원인별로 센다 */
public enum DealErrorCode implements ErrorCode {

	DEAL_NOT_FOUND(HttpStatus.NOT_FOUND, "Deal not found"),
	/** 상태 전환 불가 (예: SCHEDULED 가 아닌 특가를 오픈 · 마감 시각이 지난 특가를 오픈) */
	INVALID_DEAL_STATUS(HttpStatus.CONFLICT, "Invalid deal status"),
	/** 구매 불가 상태 (오픈 전 · 마감 · Redis 재고 키 없음) */
	DEAL_NOT_OPEN(HttpStatus.CONFLICT, "Deal is not open"),
	DEAL_SOLD_OUT(HttpStatus.CONFLICT, "Deal sold out"),
	PURCHASE_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "Purchase limit exceeded"),
	/** 같은 Idempotency-Key 의 요청이 아직 처리 중 · 같은 키를 다른 특가에 썼다 */
	IDEMPOTENCY_CONFLICT(HttpStatus.CONFLICT, "Idempotency key conflict"),
	/** 주문 생성 실패 (order-service 타임아웃 · 연결 실패 · 오류 응답). 차감한 재고는 되돌렸다 */
	ORDER_SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Order service unavailable");

	private final HttpStatus status;
	private final String title;

	DealErrorCode(HttpStatus status, String title) {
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
