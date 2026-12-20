package com.flashdeal.deal.app.deal.service;

import com.flashdeal.common.error.BusinessException;
import com.flashdeal.deal.app.deal.dto.ConsistencyReportResponse;
import com.flashdeal.deal.app.deal.error.DealErrorCode;
import com.flashdeal.deal.client.order.OrderClient;
import com.flashdeal.deal.domain.Deal;
import com.flashdeal.deal.repository.jpa.DealRepository;
import com.flashdeal.deal.repository.redis.DealStockStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

/**
 * 정합성 리포트. 모든 장애 실험의 "정합성" 측정 기준이다.
 * 주문 수는 order-service 통계에서 가져온다. order 가 응답하지 않으면 주문 수 · 유령 차감 수만 null 로 두고 나머지는 보여준다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConsistencyService {

	private final DealRepository dealRepository;
	private final DealStockStore stockStore;
	private final OrderClient orderClient;

	public ConsistencyReportResponse report(Long dealId) {
		Deal deal = dealRepository.findById(dealId)
				.orElseThrow(() -> new BusinessException(DealErrorCode.DEAL_NOT_FOUND, "특가가 없습니다. id=" + dealId));
		return ConsistencyReportResponse.of(deal, stockStore.get(dealId), activeOrderCount(dealId));
	}

	/** 재고를 차지하고 있는 주문 수 (PENDING + PAID). 취소된 주문은 재고를 돌려받았으니 빼고 센다 (6단계) */
	private Long activeOrderCount(Long dealId) {
		try {
			return orderClient.stats(dealId).active();
		} catch (RestClientException e) {
			log.warn("order stats unavailable dealId={} cause={}", dealId, e.toString());
			return null;
		}
	}
}
