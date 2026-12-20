package com.flashdeal.deal.client.order;

import com.flashdeal.common.response.ApiResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * order-service 호출. 타임아웃 · 연결 실패 · 4xx · 5xx 는 모두 {@link RestClientException} 으로 나온다.
 * 타임아웃(ResourceAccessException)이면 order 가 주문을 만들었는지 알 수 없다 — 호출한 쪽이 그 가능성을 안고 처리한다.
 */
@Component
public class OrderClient {

	private static final ParameterizedTypeReference<ApiResponse<OrderResult>> ORDER_RESPONSE =
			new ParameterizedTypeReference<>() {
			};
	private static final ParameterizedTypeReference<ApiResponse<OrderStats>> STATS_RESPONSE =
			new ParameterizedTypeReference<>() {
			};

	private final RestClient restClient;

	public OrderClient(@Qualifier("orderRestClient") RestClient restClient) {
		this.restClient = restClient;
	}

	/** PENDING 주문을 만든다. 같은 idempotencyKey 면 order 가 이미 만든 주문을 돌려준다 (null 이면 헤더를 보내지 않는다) */
	public OrderResult create(CreateOrderRequest request, String idempotencyKey) throws RestClientException {
		ApiResponse<OrderResult> response = restClient.post()
				.uri("/internal/orders")
				.headers(headers -> {
					if (idempotencyKey != null) {
						headers.set("Idempotency-Key", idempotencyKey);
					}
				})
				.body(request)
				.retrieve()
				.body(ORDER_RESPONSE);
		return data(response);
	}

	public OrderStats stats(Long dealId) throws RestClientException {
		ApiResponse<OrderStats> response = restClient.get()
				.uri("/internal/orders/stats?dealId={dealId}", dealId)
				.retrieve()
				.body(STATS_RESPONSE);
		return data(response);
	}

	private static <T> T data(ApiResponse<T> response) {
		if (response == null || response.data() == null) {
			throw new RestClientException("order-service 응답에 data 가 없습니다");
		}
		return response.data();
	}
}
