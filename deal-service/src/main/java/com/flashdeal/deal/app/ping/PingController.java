package com.flashdeal.deal.app.ping;

import com.flashdeal.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 게이트웨이 라우팅·trace 로그 확인용. */
@Tag(name = "핑", description = "게이트웨이 라우팅 · trace 로그 확인용")
@Slf4j
@RestController
public class PingController {

	@Operation(summary = "핑", description = "k6 기본 부하 테스트(load-test/ping.js) 대상. 로그에 traceId 가 찍히는지 확인할 때도 쓴다")
	@GetMapping("/api/deals/ping")
	public ApiResponse<String> ping() {
		log.info("ping");
		return ApiResponse.ok("deal-service ok");
	}
}
