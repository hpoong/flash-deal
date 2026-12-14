package com.flashdeal.gateway;

import java.util.LinkedHashMap;
import java.util.Map;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

/**
 * Circuit Breaker fallback. 라우트의 CircuitBreaker 필터가 forward:/fallback/{service} 로 넘긴다.
 * 뒤 서비스가 느리거나(TimeLimiter 초과) 죽었거나 서킷이 열려 있으면 기다리지 않고 바로 503 을 돌려준다.
 * forward 는 원래 요청의 메서드(POST 등)를 그대로 쓰므로 메서드를 제한하지 않는다.
 * 응답은 서비스들의 공통 응답(common 모듈 ApiResponse)과 같은 모양이다. Gateway 는 WebFlux 라 common 을 쓰지 않고 모양만 맞춘다.
 * <pre>{ "success": false, "data": null, "error": { "code": "SERVICE_UNAVAILABLE", "message": "...", "service": "deal" } }</pre>
 * traceId 는 넣지 않는다. WebFlux 에서 현재 span 을 꺼내려면 context propagation 을 전역으로 켜야 해서 모든 요청에 비용이 붙는다.
 */
@Slf4j
@RestController
@RequestMapping("/fallback")
public class FallbackController {

	@RequestMapping("/{service}")
	public ResponseEntity<Map<String, Object>> fallback(@PathVariable String service, ServerWebExchange exchange) {
		logCause(service, exchange);
		HttpStatus status = HttpStatus.SERVICE_UNAVAILABLE;
		Map<String, Object> error = new LinkedHashMap<>();
		error.put("code", status.name());
		error.put("message", "일시적으로 요청을 처리할 수 없습니다. 잠시 후 다시 시도해 주세요.");
		error.put("service", service);
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("success", false);
		body.put("data", null);
		body.put("error", error);
		return ResponseEntity.status(status).body(body);
	}

	/**
	 * 서킷을 열게 만든 실제 실패 원인을 남긴다. 서킷 이벤트 기록은 최근 100건뿐이라 부하 중에는 금방 밀려난다.
	 * 서킷이 열려 막힌 요청(CallNotPermittedException)은 원인이 아니고 양도 많아서 남기지 않는다.
	 */
	private void logCause(String service, ServerWebExchange exchange) {
		Throwable cause = exchange.getAttribute(ServerWebExchangeUtils.CIRCUITBREAKER_EXECUTION_EXCEPTION_ATTR);
		if (cause != null && !(cause instanceof CallNotPermittedException)) {
			log.warn("fallback {} cause={}", service, cause.toString());
		}
	}
}
