package com.flashdeal.deal.app.deal.dto;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * 특가 등록 요청. 시각은 오프셋을 붙여 보낸다 (예: {@code 2026-12-13T20:00:00+09:00}).
 * 오픈 시각이 이미 지났으면 스케줄러가 1초 안에 연다.
 */
public record CreateDealRequest(
		@NotBlank @Size(max = 100) String name,
		@NotNull @Positive Integer originalPrice,
		@NotNull @PositiveOrZero Integer dealPrice,
		@NotNull @Positive Integer quantity,
		@NotNull @Positive Integer perUserLimit,
		@NotNull OffsetDateTime openAt,
		@NotNull OffsetDateTime closeAt) {

	@AssertTrue(message = "특가는 정가보다 비쌀 수 없습니다")
	public boolean isDealPriceValid() {
		return originalPrice == null || dealPrice == null || dealPrice <= originalPrice;
	}

	@AssertTrue(message = "마감 시각은 오픈 시각보다 뒤여야 합니다")
	public boolean isPeriodValid() {
		return openAt == null || closeAt == null || openAt.isBefore(closeAt);
	}
}
