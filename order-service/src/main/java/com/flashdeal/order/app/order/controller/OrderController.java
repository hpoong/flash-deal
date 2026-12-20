package com.flashdeal.order.app.order.controller;

import com.flashdeal.common.response.ApiResponse;
import com.flashdeal.order.app.order.dto.OrderResponse;
import com.flashdeal.order.app.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 주문 조회. Gateway {@code /api/orders/**} 로 들어온다.
 * 구매 응답의 orderId 로 상태(PENDING → PAID / CANCELLED)를 확인한다. 인증이 없어 본인 주문인지는 확인하지 않는다.
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

	private final OrderService orderService;

	/** 실패: 404 ORDER_NOT_FOUND */
	@GetMapping("/{id}")
	public ApiResponse<OrderResponse> get(@PathVariable Long id) {
		return ApiResponse.ok(orderService.get(id));
	}
}
