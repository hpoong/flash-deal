package com.flashdeal.deal.app.deal.controller;

import java.util.List;

import com.flashdeal.common.response.ApiResponse;
import com.flashdeal.deal.app.deal.dto.CreateDealRequest;
import com.flashdeal.deal.app.deal.dto.DealResponse;
import com.flashdeal.deal.app.deal.dto.DealSummaryResponse;
import com.flashdeal.deal.app.deal.dto.PurchaseResponse;
import com.flashdeal.deal.app.deal.service.DealService;
import com.flashdeal.deal.app.deal.service.PurchaseService;
import com.flashdeal.deal.domain.DealStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 특가 등록 · 조회 · 구매. Gateway {@code /api/deals/**} 로 들어온다 */
@Tag(name = "특가", description = "특가 등록 · 조회 · 구매. Gateway(7000) /api/deals/** 로 들어온다")
@RestController
@RequestMapping("/api/deals")
@RequiredArgsConstructor
public class DealController {

	private final DealService dealService;
	private final PurchaseService purchaseService;

	@Operation(summary = "특가 등록", description = """
			SCHEDULED 상태로 등록한다. 오픈 시각이 되면 스케줄러가 1초 안에 OPEN 으로 바꾸고 Redis 에 재고를 적재한다.
			오픈 시각이 이미 지났으면 등록 직후 바로 열린다.
			시각은 오프셋을 붙여 보낸다 (예: 2026-12-13T20:00:00+09:00).

			실패: 400 BAD_REQUEST (필수값 누락 · 특가 > 정가 · 마감 ≤ 오픈)""")
	@PostMapping
	public ApiResponse<DealResponse> create(@Valid @RequestBody CreateDealRequest request) {
		return ApiResponse.ok(dealService.create(request));
	}

	@Operation(summary = "특가 목록", description = """
			오픈 시각 최신순. status 를 주면 그 상태만 조회한다.
			남은 재고는 넣지 않는다 (특가마다 Redis 를 부르게 되므로). 재고는 상세에서 본다.""")
	@GetMapping
	public ApiResponse<List<DealSummaryResponse>> list(
			@Parameter(description = "상태 필터. 없으면 전체") @RequestParam(required = false) DealStatus status) {
		return ApiResponse.ok(dealService.list(status));
	}

	@Operation(summary = "특가 상세", description = """
			DB 의 특가 정보 + Redis 의 남은 재고(remainingStock). 오픈 전이면 remainingStock 은 null.

			실패: 404 DEAL_NOT_FOUND""")
	@GetMapping("/{id}")
	public ApiResponse<DealResponse> get(@Parameter(description = "특가 ID") @PathVariable Long id) {
		return ApiResponse.ok(dealService.get(id));
	}

	@Operation(summary = "특가 구매", description = """
			1개를 산다. 사용자는 X-User-Id 헤더로 구분한다 (인증 없음 · k6 가 VU 마다 다른 값을 보낸다).
			상태 확인(DB) → 1인 구매 제한 확인 → 재고 차감(Redis) → 주문 생성(order-service, PENDING) → 202.
			결제는 비동기로 이어진다. 결과는 GET /api/orders/{orderId} 로 확인한다.
			차감 방식은 설정 deal.stock.strategy 로 고른다: naive(기본 · 동시 요청에서 초과 판매) · lua(원자 실행).

			Idempotency-Key(선택 · 최대 100자): 재시도할 때 같은 값을 보내면 두 번째부터는 처리하지 않고 첫 결과를 돌려준다.
			없으면 보낼 때마다 새로 산다.

			실패: 400 BAD_REQUEST (X-User-Id 없음 · 양수 아님 · 키 100자 초과) · 404 DEAL_NOT_FOUND ·
			409 DEAL_NOT_OPEN (오픈 전 · 마감) · 409 DEAL_SOLD_OUT · 409 PURCHASE_LIMIT_EXCEEDED ·
			409 IDEMPOTENCY_CONFLICT (같은 키가 처리 중 · 다른 특가에 쓴 키) ·
			503 ORDER_SERVICE_UNAVAILABLE (주문 생성 실패 · 차감한 재고는 되돌림)""")
	@PostMapping("/{id}/purchase")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public ApiResponse<PurchaseResponse> purchase(
			@Parameter(description = "특가 ID") @PathVariable Long id,
			@Parameter(description = "구매자 ID") @RequestHeader("X-User-Id") @Positive Long userId,
			@Parameter(description = "멱등키 (예: UUID). 재시도할 때 같은 값") @RequestHeader(name = "Idempotency-Key", required = false)
			@Size(min = 1, max = 100) String idempotencyKey) {
		return ApiResponse.ok(purchaseService.purchase(id, userId, idempotencyKey));
	}
}
