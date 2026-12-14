package com.flashdeal.deal.app.deal.dto;

import java.time.Instant;

import com.flashdeal.deal.domain.Deal;
import com.flashdeal.deal.domain.DealStatus;

/** 특가 상세. remainingStock 은 Redis 남은 재고이고, 오픈 전이면 null */
public record DealResponse(
		Long id,
		String name,
		int originalPrice,
		int dealPrice,
		int quantity,
		Integer remainingStock,
		int perUserLimit,
		Instant openAt,
		Instant closeAt,
		DealStatus status) {

	public static DealResponse of(Deal deal, Integer remainingStock) {
		return new DealResponse(deal.getId(), deal.getName(), deal.getOriginalPrice(), deal.getDealPrice(),
				deal.getQuantity(), remainingStock, deal.getPerUserLimit(), deal.getOpenAt(), deal.getCloseAt(),
				deal.getStatus());
	}
}
