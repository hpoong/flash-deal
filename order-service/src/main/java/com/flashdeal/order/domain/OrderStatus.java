package com.flashdeal.order.domain;

/**
 * 주문 상태. {@code PENDING → PAID / CANCELLED}
 * <ul>
 *   <li>PENDING · 주문 생성됨, 결제 대기. deal-service 가 재고를 이미 차감했다</li>
 *   <li>PAID · 결제 성공 (6단계)</li>
 *   <li>CANCELLED · 결제 실패. deal-service 가 재고를 되돌린다 (6단계 보상)</li>
 * </ul>
 * 나중에 {@code EXPIRED} 가 추가된다 (RabbitMQ 9번 · Saga 타임아웃). 테이블 CHECK 제약도 같이 바꾼다.
 */
public enum OrderStatus {
	PENDING,
	PAID,
	CANCELLED
}
