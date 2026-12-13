package com.flashdeal.common.error;

/**
 * 업무 규칙 위반 (재고 소진 · 구매 제한 초과 등). {@link GlobalExceptionHandler} 가 {@link ErrorCode} 의 상태 코드로 응답한다.
 * 예상된 실패라 로그를 남기지 않는다. 특가 오픈 순간에는 초당 수천 건이 나올 수 있다.
 */
public class BusinessException extends RuntimeException {

	private final ErrorCode errorCode;

	public BusinessException(ErrorCode errorCode) {
		this(errorCode, errorCode.title());
	}

	public BusinessException(ErrorCode errorCode, String detail) {
		super(detail);
		this.errorCode = errorCode;
	}

	public ErrorCode getErrorCode() {
		return errorCode;
	}

	/** 스택 트레이스를 만들지 않는다. 로그를 남기지 않으니 필요 없고, 부하 중 생성 비용만 든다. */
	@Override
	public synchronized Throwable fillInStackTrace() {
		return this;
	}
}
