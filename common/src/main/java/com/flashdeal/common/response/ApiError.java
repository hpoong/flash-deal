package com.flashdeal.common.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 실패 응답의 {@code error}. {@code errors} · {@code traceId} 는 값이 있을 때만 싣는다.
 *
 * @param code    {@link com.flashdeal.common.error.ErrorCode} 이름 또는 HTTP 상태 이름 (예: {@code DEAL_SOLD_OUT}, {@code NOT_FOUND}).
 *                k6 측정에서 에러를 원인별로 나눠 세는 기준이다
 * @param message 사람이 읽는 설명 (요청마다 바뀔 수 있다)
 * @param errors  요청 값 검증 실패일 때 필드별 메시지
 * @param traceId 응답 하나로 로그 전체를 찾는 값
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String code, String message, List<FieldError> errors, String traceId) {

	public record FieldError(String field, String message) {
	}
}
