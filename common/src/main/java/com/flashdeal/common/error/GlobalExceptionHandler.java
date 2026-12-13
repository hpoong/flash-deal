package com.flashdeal.common.error;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 모든 서비스의 에러 응답을 같은 모양으로 만든다 (RFC 9457 ProblemDetail + code + traceId).
 *
 * <pre>
 * { "type": "about:blank", "title": "Deal sold out", "status": 409, "detail": "...",
 *   "instance": "/api/deals/1/purchase", "code": "DEAL_SOLD_OUT", "traceId": "6b16b90e..." }
 * </pre>
 *
 * <ul>
 *   <li>업무 예외 ({@link BusinessException}) → 그 {@link ErrorCode}</li>
 *   <li>Spring MVC 예외 (없는 경로 · 잘못된 요청 등) → 부모 클래스가 만든 응답에 HTTP 상태 이름을 code 로 붙인다 (예: {@code NOT_FOUND})</li>
 *   <li>그 밖의 예외 → 500 {@code INTERNAL_SERVER_ERROR}. 내부 메시지는 응답에 싣지 않고 로그에만 남긴다</li>
 * </ul>
 *
 * 서비스는 common 모듈 의존성을 추가하고 {@code @SpringBootApplication(scanBasePackages = "com.flashdeal")} 로 이 패키지까지 스캔한다.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private final ObjectProvider<Tracer> tracer;

	public GlobalExceptionHandler(ObjectProvider<Tracer> tracer) {
		this.tracer = tracer;
	}

	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ProblemDetail> handleBusiness(BusinessException ex) {
		ErrorCode errorCode = ex.getErrorCode();
		ProblemDetail body = ProblemDetail.forStatusAndDetail(errorCode.status(), ex.getMessage());
		body.setTitle(errorCode.title());
		return ResponseEntity.status(errorCode.status()).body(enrich(body, errorCode.name()));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
		log.error("unexpected error", ex);
		HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
		ProblemDetail body = ProblemDetail.forStatusAndDetail(status, "요청을 처리하는 중 오류가 발생했습니다.");
		return ResponseEntity.status(status).body(enrich(body, status.name()));
	}

	/** 부모 클래스가 처리한 Spring MVC 예외의 응답. 모든 경로가 이 메서드를 거쳐 응답을 만든다. */
	@Override
	protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers,
			HttpStatusCode statusCode, WebRequest request) {
		if (body instanceof ProblemDetail problemDetail) {
			HttpStatus status = HttpStatus.resolve(statusCode.value());
			enrich(problemDetail, status != null ? status.name() : String.valueOf(statusCode.value()));
		}
		return super.createResponseEntity(body, headers, statusCode, request);
	}

	private ProblemDetail enrich(ProblemDetail body, String code) {
		body.setProperty("code", code);
		// 응답 하나로 로그 전체를 찾는다. 현재 span 이 없으면 빼고 보낸다
		Tracer current = tracer.getIfAvailable();
		Span span = current != null ? current.currentSpan() : null;
		if (span != null) {
			body.setProperty("traceId", span.context().traceId());
		}
		return body;
	}
}
