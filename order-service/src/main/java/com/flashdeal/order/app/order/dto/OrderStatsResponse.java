package com.flashdeal.order.app.order.dto;

import java.util.List;

import com.flashdeal.order.domain.OrderStatus;
import com.flashdeal.order.repository.jpa.OrderRepository.StatusCount;

/**
 * 특가 하나의 주문 통계. deal-service 정합성 리포트가 쓴다.
 *
 * @param total  전체 주문 수
 * @param active 재고를 차지하고 있는 주문 수 = PENDING + PAID. 정상이면 deal 의 차감 수와 같다
 */
public record OrderStatsResponse(Long dealId, long total, long pending, long paid, long cancelled, long active) {

	public static OrderStatsResponse of(Long dealId, List<StatusCount> counts) {
		long pending = count(counts, OrderStatus.PENDING);
		long paid = count(counts, OrderStatus.PAID);
		long cancelled = count(counts, OrderStatus.CANCELLED);
		return new OrderStatsResponse(dealId, pending + paid + cancelled, pending, paid, cancelled, pending + paid);
	}

	private static long count(List<StatusCount> counts, OrderStatus status) {
		return counts.stream().filter(c -> c.getStatus() == status).mapToLong(StatusCount::getCount).sum();
	}
}
