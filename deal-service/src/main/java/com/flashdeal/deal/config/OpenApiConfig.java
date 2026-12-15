package com.flashdeal.deal.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger UI 상단 정보. 문서는 http://localhost:7001/swagger-ui.html */
@Configuration
public class OpenApiConfig {

	@Bean
	OpenAPI openApi() {
		return new OpenAPI().info(new Info()
				.title("deal-service API")
				.version("v1")
				.description("""
						특가 등록 · 조회 · 오픈 · 구매 · 정합성 리포트. 모든 응답은 공통 응답 { success, data, error } 로 감싼다.
						실패 시 HTTP 상태 코드는 원인에 맞게 내려가고, error.code 로 원인을 구분한다."""));
	}
}
