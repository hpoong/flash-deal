package com.flashdeal.order.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 주문. JPQL 에서 {@code Order} 는 예약어(ORDER BY)라 엔티티 이름을 {@code Orders} 로 둔다 (쿼리는 {@code from Orders o}).
 */
@Entity(name = "Orders")
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long dealId;

	private Long userId;

	private int quantity;

	private long amount;

	@Enumerated(EnumType.STRING)
	private OrderStatus status;

	@Version
	private long version;

	@Column(updatable = false)
	private String idempotencyKey;

	@Column(updatable = false)
	private Instant createdAt;

	private Instant updatedAt;

	public static Order create(Long dealId, Long userId, int quantity, long amount, String idempotencyKey,
			Instant now) {
		Order order = new Order();
		order.dealId = dealId;
		order.userId = userId;
		order.quantity = quantity;
		order.amount = amount;
		order.status = OrderStatus.PENDING;
		order.idempotencyKey = idempotencyKey;
		order.createdAt = now;
		order.updatedAt = now;
		return order;
	}
}
