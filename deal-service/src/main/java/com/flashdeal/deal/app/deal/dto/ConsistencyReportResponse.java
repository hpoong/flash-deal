package com.flashdeal.deal.app.deal.dto;

import com.flashdeal.deal.domain.Deal;
import com.flashdeal.deal.domain.DealStatus;

/**
 * 정합성 리포트. 정상이면 oversoldCount = 0, phantomCount = 0.
 *
 * @param quantity         처음 수량 (DB)
 * @param remainingStock   남은 재고 (Redis). 오픈 전이면 null. 음수면 초과 판매
 * @param decrementedCount 차감 수 = quantity − remainingStock (Redis 에서 실제로 깎인 개수)
 * @param oversoldCount    초과 판매 수 = 차감 수가 처음 수량을 넘은 만큼
 * @param orderCount       재고를 차지하는 주문 수 = PENDING + PAID (order-service). order 가 응답하지 않으면 null
 * @param phantomCount     유령 차감 수 = 차감 수 − 주문 수. 양수면 재고는 깎였는데 주문이 없다 (되돌리기 실패).
 *                         음수면 반대로 재고 없이 주문만 있다 (응답 대기 초과 뒤 order 는 만들었는데 deal 은 되돌림)
 */
public record ConsistencyReportResponse(
		Long dealId,
		DealStatus status,
		int quantity,
		Integer remainingStock,
		Integer decrementedCount,
		Integer oversoldCount,
		Long orderCount,
		Long phantomCount) {

	public static ConsistencyReportResponse of(Deal deal, Integer remainingStock, Long orderCount) {
		if (remainingStock == null) {
			return new ConsistencyReportResponse(deal.getId(), deal.getStatus(), deal.getQuantity(), null, null, null,
					orderCount, null);
		}
		int decremented = deal.getQuantity() - remainingStock;
		int oversold = Math.max(0, decremented - deal.getQuantity());
		Long phantom = orderCount != null ? decremented - orderCount : null;
		return new ConsistencyReportResponse(deal.getId(), deal.getStatus(), deal.getQuantity(), remainingStock,
				decremented, oversold, orderCount, phantom);
	}
}
