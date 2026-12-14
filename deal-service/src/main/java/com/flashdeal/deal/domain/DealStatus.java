package com.flashdeal.deal.domain;

/**
 * 특가 상태. {@code SCHEDULED → OPEN → SOLD_OUT / CLOSED}
 * <ul>
 *   <li>SCHEDULED · 등록됨, 오픈 전. Redis 재고 없음</li>
 *   <li>OPEN · 구매 가능. 오픈할 때 Redis 에 재고를 적재한다</li>
 *   <li>SOLD_OUT · 재고 소진 (3단계 구매에서 전환)</li>
 *   <li>CLOSED · 마감 시각이 지남</li>
 * </ul>
 */
public enum DealStatus {
	SCHEDULED,
	OPEN,
	SOLD_OUT,
	CLOSED
}
