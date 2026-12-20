package com.flashdeal.payment.app.payment.controller;

import com.flashdeal.common.response.ApiResponse;
import com.flashdeal.payment.app.payment.dto.PaymentResponse;
import com.flashdeal.payment.app.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 서비스 간 호출 전용. Gateway 는 {@code /internal/**} 를 라우트하지 않는다.
 * RabbitMQ 9번(Saga 타임아웃)에서 order 가 "결제 결과 이벤트가 안 오는 주문"의 실제 결제 상태를 확인할 때 쓴다.
 */
@RestController
@RequestMapping("/internal/payments")
@RequiredArgsConstructor
public class InternalPaymentController {

	private final PaymentService paymentService;

	/** 실패: 404 PAYMENT_NOT_FOUND (아직 결과 없음) */
	@GetMapping("/{orderId}")
	public ApiResponse<PaymentResponse> get(@PathVariable Long orderId) {
		return ApiResponse.ok(paymentService.get(orderId));
	}
}
