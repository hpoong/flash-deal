package com.flashdeal.deal.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 특가 상품 원본. 상태 전환(오픈 · 마감)은 엔티티 수정이 아니라 {@link com.flashdeal.deal.repository.jpa.DealRepository} 의 조건부 UPDATE 로 한다.
 * 스케줄러와 관리 API 가 동시에 오픈해도 "SCHEDULED 인 것만" 바뀌어 한 번만 성공한다.
 */
@Entity
@Table(name = "deal")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Deal {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String name;

	private int originalPrice;

	private int dealPrice;

	/** 등록 시 총수량. 남은 재고는 Redis 에 있다 */
	private int quantity;

	private int perUserLimit;

	private Instant openAt;

	private Instant closeAt;

	@Enumerated(EnumType.STRING)
	private DealStatus status;

	@Column(updatable = false)
	private Instant createdAt;

	private Instant updatedAt;

	/** 지금 살 수 있나 = OPEN 이고 마감 전. 마감 스케줄러가 돌기 전(최대 1초)에도 마감 시각이 지났으면 막는다 */
	public boolean isPurchasable(Instant now) {
		return status == DealStatus.OPEN && now.isBefore(closeAt);
	}

	public static Deal create(String name, int originalPrice, int dealPrice, int quantity, int perUserLimit,
			Instant openAt, Instant closeAt, Instant now) {
		Deal deal = new Deal();
		deal.name = name;
		deal.originalPrice = originalPrice;
		deal.dealPrice = dealPrice;
		deal.quantity = quantity;
		deal.perUserLimit = perUserLimit;
		deal.openAt = openAt;
		deal.closeAt = closeAt;
		deal.status = DealStatus.SCHEDULED;
		deal.createdAt = now;
		deal.updatedAt = now;
		return deal;
	}
}
