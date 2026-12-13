package com.flashdeal.common.error;

import org.springframework.http.HttpStatus;

/**
 * 에러 응답의 {@code code} 값. 서비스마다 enum 으로 구현한다 (예: deal-service 의 {@code DEAL_SOLD_OUT}).
 * k6 측정에서 에러를 원인별로 나눠 세는 기준이라, 같은 원인에는 항상 같은 코드를 쓴다.
 */
public interface ErrorCode {

	/** 응답 {@code code}. enum 상수 이름을 그대로 쓴다. */
	String name();

	HttpStatus status();

	/** 응답 {@code title}. 원인 종류를 나타내는 짧은 영어 문장 (요청마다 바뀌는 내용은 detail 에 쓴다). */
	String title();
}
