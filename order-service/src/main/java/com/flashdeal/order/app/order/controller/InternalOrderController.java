package com.flashdeal.order.app.order.controller;

import com.flashdeal.common.response.ApiResponse;
import com.flashdeal.order.app.order.dto.CreateOrderRequest;
import com.flashdeal.order.app.order.dto.CreateOrderResult;
import com.flashdeal.order.app.order.dto.OrderResponse;
import com.flashdeal.order.app.order.dto.OrderStatsResponse;
import com.flashdeal.order.app.order.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 서비스 간 호출 전용 (deal-service 가 부른다). Gateway 는 {@code /internal/**} 를 라우트하지 않아 외부에서 닿지 않는다.
 */
@RestController
@RequestMapping("/internal/orders")
@RequiredArgsConstructor
public class InternalOrderController {

	private final OrderService orderService;

	/**
	 * PENDING 주문 생성. 새로 만들면 201, 같은 Idempotency-Key 로 이미 만든 주문을 돌려주면 200.
	 * 실패: 400 BAD_REQUEST (본문 검증 · 키 100자 초과)
	 */
	@PostMapping
	public ResponseEntity<ApiResponse<OrderResponse>> create(
			@RequestHeader(name = "Idempotency-Key", required = false) @Size(max = 100) String idempotencyKey,
			@Valid @RequestBody CreateOrderRequest request) {
		CreateOrderResult result = orderService.create(request, idempotencyKey);
		HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
		return ResponseEntity.status(status).body(ApiResponse.ok(result.order()));
	}

	/** 특가 하나의 상태별 주문 수. deal-service 정합성 리포트용 */
	@GetMapping("/stats")
	public ApiResponse<OrderStatsResponse> stats(@RequestParam Long dealId) {
		return ApiResponse.ok(orderService.stats(dealId));
	}
}
