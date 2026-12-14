package com.flashdeal.common.response;

/**
 * 모든 API 의 공통 응답. 성공이면 {@code data}, 실패면 {@code error} 가 채워진다.
 * HTTP 상태 코드는 그대로 쓴다 (실패를 200 으로 감추지 않는다). k6 · Circuit Breaker 가 상태 코드로 실패를 센다.
 *
 * <pre>
 * 성공 { "success": true,  "data": { ... }, "error": null }
 * 실패 { "success": false, "data": null,
 *        "error": { "code": "DEAL_NOT_FOUND", "message": "특가가 없습니다. id=1", "traceId": "6b16b90e..." } }
 * </pre>
 */
public record ApiResponse<T>(boolean success, T data, ApiError error) {

	public static <T> ApiResponse<T> ok(T data) {
		return new ApiResponse<>(true, data, null);
	}

	public static ApiResponse<Void> fail(ApiError error) {
		return new ApiResponse<>(false, null, error);
	}
}
