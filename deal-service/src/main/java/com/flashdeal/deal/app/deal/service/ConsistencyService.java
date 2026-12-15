package com.flashdeal.deal.app.deal.service;

import com.flashdeal.common.error.BusinessException;
import com.flashdeal.deal.app.deal.dto.ConsistencyReportResponse;
import com.flashdeal.deal.app.deal.error.DealErrorCode;
import com.flashdeal.deal.domain.Deal;
import com.flashdeal.deal.repository.jpa.DealRepository;
import com.flashdeal.deal.repository.redis.DealStockStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 정합성 리포트. 모든 장애 실험의 "정합성" 측정 기준이다.
 * 3단계에는 주문이 없어서 주문 수 · 유령 차감 수는 null. 4단계에서 order-service 통계를 붙인다.
 */
@Service
@RequiredArgsConstructor
public class ConsistencyService {

	private final DealRepository dealRepository;
	private final DealStockStore stockStore;

	public ConsistencyReportResponse report(Long dealId) {
		Deal deal = dealRepository.findById(dealId)
				.orElseThrow(() -> new BusinessException(DealErrorCode.DEAL_NOT_FOUND, "특가가 없습니다. id=" + dealId));
		return ConsistencyReportResponse.of(deal, stockStore.get(dealId), null);
	}
}
