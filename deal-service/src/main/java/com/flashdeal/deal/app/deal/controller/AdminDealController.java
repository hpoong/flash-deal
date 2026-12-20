package com.flashdeal.deal.app.deal.controller;

import com.flashdeal.common.response.ApiResponse;
import com.flashdeal.deal.app.deal.dto.ConsistencyReportResponse;
import com.flashdeal.deal.app.deal.dto.DealResponse;
import com.flashdeal.deal.app.deal.service.ConsistencyService;
import com.flashdeal.deal.app.deal.service.DealService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 실험용 관리 API. Gateway 는 {@code /admin/**} 를 라우트하지 않으므로 deal-service(7001)로 직접 부른다.
 * 예: {@code curl -X POST localhost:7001/admin/deals/1/open}
 */
@Tag(name = "특가 관리", description = "실험용 관리 API. Gateway 는 /admin/** 를 라우트하지 않으므로 deal-service(7001)로 직접 부른다")
@RestController
@RequestMapping("/admin/deals")
@RequiredArgsConstructor
public class AdminDealController {

	private final DealService dealService;
	private final ConsistencyService consistencyService;

	@Operation(summary = "특가 즉시 오픈", description = """
			오픈 시각을 기다리지 않고 바로 연다. open_at 은 지금 시각으로 바뀌고 Redis 에 재고를 적재한다.
			스케줄러와 동시에 열어도 한 번만 성공한다 (조건부 UPDATE).

			실패: 404 DEAL_NOT_FOUND · 409 INVALID_DEAL_STATUS (SCHEDULED 가 아니거나 마감 시각이 지남)""")
	@PostMapping("/{id}/open")
	public ApiResponse<DealResponse> open(@Parameter(description = "특가 ID") @PathVariable Long id) {
		return ApiResponse.ok(dealService.open(id));
	}

	@Operation(summary = "정합성 리포트", description = """
			처음 수량(DB) · 남은 재고(Redis) · 차감 수 · 초과 판매 수 · 주문 수(order-service) · 유령 차감 수. 부하 테스트가 끝난 뒤 본다.
			정상이면 oversoldCount = 0 · phantomCount = 0. order-service 가 응답하지 않으면 주문 수 · 유령 차감 수는 null.
			예: curl localhost:7001/admin/deals/1/consistency

			실패: 404 DEAL_NOT_FOUND""")
	@GetMapping("/{id}/consistency")
	public ApiResponse<ConsistencyReportResponse> consistency(@Parameter(description = "특가 ID") @PathVariable Long id) {
		return ApiResponse.ok(consistencyService.report(id));
	}
}
