package com.flashdeal.deal.domain;

/**
 * 특가 상태. {@code SCHEDULED → OPEN → SOLD_OUT / CLOSED}
 * <ul>
 *   <li>SCHEDULED · 등록됨, 오픈 전. Redis 재고 없음</li>
 *   <li>OPEN · 구매 가능. 오픈할 때 Redis 에 재고를 적재한다</li>
 *   <li>SOLD_OUT · 재고 소진. 마지막 재고를 판 구매 요청이 OPEN → SOLD_OUT 으로 바꾼다</li>
 *   <li>CLOSED · 마감 시각이 지남</li>
 * </ul>
 */
public enum DealStatus {
	SCHEDULED,
	OPEN,
	SOLD_OUT,
	CLOSED
}
