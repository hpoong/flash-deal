package com.flashdeal.deal.app.deal.error;

import com.flashdeal.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

/** deal-service 업무 에러. 구매 관련 코드(DEAL_NOT_OPEN · DEAL_SOLD_OUT 등)는 3단계에서 추가한다 */
public enum DealErrorCode implements ErrorCode {

	DEAL_NOT_FOUND(HttpStatus.NOT_FOUND, "Deal not found"),
	/** 상태 전환 불가 (예: SCHEDULED 가 아닌 특가를 오픈 · 마감 시각이 지난 특가를 오픈) */
	INVALID_DEAL_STATUS(HttpStatus.CONFLICT, "Invalid deal status");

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
