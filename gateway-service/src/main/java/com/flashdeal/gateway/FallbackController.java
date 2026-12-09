package com.flashdeal.gateway;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Circuit Breaker fallback. 라우트의 CircuitBreaker 필터가 forward:/fallback/{service} 로 넘긴다.
 * 뒤 서비스가 느리거나(TimeLimiter 초과) 죽었거나 서킷이 열려 있으면 기다리지 않고 바로 503 을 돌려준다.
 * forward 는 원래 요청의 메서드(POST 등)를 그대로 쓰므로 메서드를 제한하지 않는다.
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

	@RequestMapping("/{service}")
	public ResponseEntity<Map<String, String>> fallback(@PathVariable String service) {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
				"code", "SERVICE_UNAVAILABLE",
				"service", service,
				"message", "일시적으로 요청을 처리할 수 없습니다. 잠시 후 다시 시도해 주세요."));
	}
}
