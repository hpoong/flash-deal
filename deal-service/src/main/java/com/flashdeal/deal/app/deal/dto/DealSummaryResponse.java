package com.flashdeal.deal.app.deal.dto;

import java.time.Instant;

import com.flashdeal.deal.domain.Deal;
import com.flashdeal.deal.domain.DealStatus;

/** 특가 목록 한 줄. 남은 재고는 넣지 않는다 (특가마다 Redis 를 한 번씩 부르게 된다). 상세에서 본다 */
public record DealSummaryResponse(
		Long id,
		String name,
		int originalPrice,
		int dealPrice,
		Instant openAt,
		Instant closeAt,
		DealStatus status) {

	public static DealSummaryResponse of(Deal deal) {
		return new DealSummaryResponse(deal.getId(), deal.getName(), deal.getOriginalPrice(), deal.getDealPrice(),
				deal.getOpenAt(), deal.getCloseAt(), deal.getStatus());
	}
}
