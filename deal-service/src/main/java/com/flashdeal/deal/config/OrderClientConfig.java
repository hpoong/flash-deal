package com.flashdeal.deal.config;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * order-service 호출용 RestClient. 기본값(연결 · 응답 무한 대기)을 쓰지 않는다 — order 가 멈추면 구매 요청 스레드가 전부 묶인다.
 * <p>
 * 자동 구성된 {@link RestClient.Builder} 로 만들어야 traceparent 헤더가 붙어 order 로그와 같은 traceId 로 이어진다.
 * 재시도는 넣지 않는다. 응답 대기 시간이 지나도 order 는 주문을 만들었을 수 있고, 장애 중 재시도는 부하만 키운다.
 */
@Configuration
public class OrderClientConfig {

	@Bean
	RestClient orderRestClient(RestClient.Builder builder,
			@Value("${services.order-url}") String baseUrl,
			@Value("${deal.order-client.connect-timeout}") Duration connectTimeout,
			@Value("${deal.order-client.read-timeout}") Duration readTimeout) {
		HttpClient httpClient = HttpClient.newBuilder()
				.version(HttpClient.Version.HTTP_1_1)   // 기본 HTTP/2 는 평문(h2c) 업그레이드를 시도한다. Tomcat 은 HTTP/1.1 로 받는다
				.connectTimeout(connectTimeout)
				.build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(readTimeout);
		return builder.baseUrl(baseUrl).requestFactory(requestFactory).build();
	}
}
