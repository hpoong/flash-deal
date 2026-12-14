package com.flashdeal.deal.app.deal.controller;

import java.util.List;

import com.flashdeal.common.response.ApiResponse;
import com.flashdeal.deal.app.deal.dto.CreateDealRequest;
import com.flashdeal.deal.app.deal.dto.DealResponse;
import com.flashdeal.deal.app.deal.dto.DealSummaryResponse;
import com.flashdeal.deal.app.deal.service.DealService;
import com.flashdeal.deal.domain.DealStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 특가 등록 · 조회. Gateway {@code /api/deals/**} 로 들어온다 */
@Tag(name = "특가", description = "특가 등록 · 조회. Gateway(7000) /api/deals/** 로 들어온다")
@RestController
@RequestMapping("/api/deals")
@RequiredArgsConstructor
public class DealController {

	private final DealService dealService;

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
}
