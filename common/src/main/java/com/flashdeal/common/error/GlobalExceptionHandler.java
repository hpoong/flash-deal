package com.flashdeal.common.error;

import java.util.List;

import com.flashdeal.common.response.ApiError;
import com.flashdeal.common.response.ApiResponse;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 모든 서비스의 에러 응답을 공통 응답({@link ApiResponse}) 모양으로 만든다. HTTP 상태 코드는 원인에 맞게 그대로 쓴다.
 *
 * <pre>
 * { "success": false, "data": null,
 *   "error": { "code": "DEAL_SOLD_OUT", "message": "...", "traceId": "6b16b90e..." } }
 * </pre>
 *
 * <ul>
 *   <li>업무 예외 ({@link BusinessException}) → 그 {@link ErrorCode}</li>
 *   <li>Spring MVC 예외 (없는 경로 · 잘못된 요청 등) → HTTP 상태 이름을 code 로 쓴다 (예: {@code NOT_FOUND})</li>
 *   <li>요청 값 검증 실패 ({@code @Valid}) → 400 {@code BAD_REQUEST} + {@code errors: [{field, message}]}</li>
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
	public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException ex) {
		ErrorCode errorCode = ex.getErrorCode();
		return ResponseEntity.status(errorCode.status()).body(fail(errorCode.name(), ex.getMessage(), null));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
		log.error("unexpected error", ex);
		HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
		return ResponseEntity.status(status).body(fail(status.name(), "요청을 처리하는 중 오류가 발생했습니다.", null));
	}

	/** 기본 응답은 "Invalid request content." 한 줄뿐이라 어느 필드가 틀렸는지 알 수 없다. 필드별 메시지를 붙인다 */
	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<ApiError.FieldError> errors = ex.getBindingResult().getFieldErrors().stream()
				.map(error -> new ApiError.FieldError(error.getField(), String.valueOf(error.getDefaultMessage())))
				.toList();
		ApiResponse<Void> body = fail(HttpStatus.BAD_REQUEST.name(), "요청 값이 올바르지 않습니다.", errors);
		return handleExceptionInternal(ex, body, headers, status, request);
	}

	/**
	 * 부모 클래스가 처리한 Spring MVC 예외의 응답. 모든 경로가 이 메서드를 거쳐 응답을 만든다.
	 * 부모가 만든 ProblemDetail 을 공통 응답으로 바꾼다.
	 */
	@Override
	protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers,
			HttpStatusCode statusCode, WebRequest request) {
		if (body instanceof ProblemDetail problemDetail) {
			HttpStatus status = HttpStatus.resolve(statusCode.value());
			String code = status != null ? status.name() : String.valueOf(statusCode.value());
			String message = problemDetail.getDetail() != null ? problemDetail.getDetail() : problemDetail.getTitle();
			body = fail(code, message, null);
		}
		return super.createResponseEntity(body, headers, statusCode, request);
	}

	private ApiResponse<Void> fail(String code, String message, List<ApiError.FieldError> errors) {
		return ApiResponse.fail(new ApiError(code, message, errors, currentTraceId()));
	}

	/** 응답 하나로 로그 전체를 찾는다. 현재 span 이 없으면 null (응답에서 빠진다) */
	private String currentTraceId() {
		Tracer current = tracer.getIfAvailable();
		Span span = current != null ? current.currentSpan() : null;
		return span != null ? span.context().traceId() : null;
	}
}
