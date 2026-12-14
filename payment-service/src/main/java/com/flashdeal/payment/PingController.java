package com.flashdeal.payment;

import com.flashdeal.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 게이트웨이 라우팅·trace 로그 확인용. */
@Slf4j
@RestController
public class PingController {

	@GetMapping("/api/payments/ping")
	public ApiResponse<String> ping() {
		log.info("ping");
		return ApiResponse.ok("payment-service ok");
	}
}
