package com.flashdeal.deal.app.deal.service;

import java.time.Clock;

import com.flashdeal.common.error.BusinessException;
import com.flashdeal.deal.app.deal.dto.PurchaseResponse;
import com.flashdeal.deal.app.deal.error.DealErrorCode;
import com.flashdeal.deal.domain.Deal;
import com.flashdeal.deal.domain.DealStatus;
import com.flashdeal.deal.repository.jpa.DealRepository;
import com.flashdeal.deal.repository.redis.stock.DecrementResult;
import com.flashdeal.deal.repository.redis.stock.StockDecrementer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 구매 = 상태 확인(DB) → 1인 제한 확인 · 재고 차감(Redis). 3단계에서는 주문을 만들지 않는다 (4단계).
 * <p>
 * 트랜잭션을 걸지 않는다. Redis 를 부르는 동안 DB 커넥션을 붙잡지 않으려고. 상태 조회는 짧은 읽기 하나로 끝난다.
 * 차감 방식은 {@code deal.stock.strategy} (naive · lua) 로 고른다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PurchaseService {

	private final DealRepository dealRepository;
	private final StockDecrementer stockDecrementer;
	private final Clock clock;

	public PurchaseResponse purchase(Long dealId, Long userId) {
		Deal deal = dealRepository.findById(dealId)
				.orElseThrow(() -> new BusinessException(DealErrorCode.DEAL_NOT_FOUND, "특가가 없습니다. id=" + dealId));
		if (deal.getStatus() == DealStatus.SOLD_OUT) {
			throw new BusinessException(DealErrorCode.DEAL_SOLD_OUT);
		}
		if (!deal.isPurchasable(clock.instant())) {
			throw new BusinessException(DealErrorCode.DEAL_NOT_OPEN, "구매할 수 없는 특가입니다. status=" + deal.getStatus());
		}

		DecrementResult result = stockDecrementer.decrement(dealId, userId, deal.getPerUserLimit());
		switch (result.outcome()) {
			case NOT_LOADED -> {
				log.warn("deal is OPEN but stock key is missing id={}", dealId);
				throw new BusinessException(DealErrorCode.DEAL_NOT_OPEN, "재고가 준비되지 않았습니다. id=" + dealId);
			}
			case LIMIT_EXCEEDED -> throw new BusinessException(DealErrorCode.PURCHASE_LIMIT_EXCEEDED,
					"1인 구매 제한 " + deal.getPerUserLimit() + "개를 넘었습니다");
			case SOLD_OUT -> throw new BusinessException(DealErrorCode.DEAL_SOLD_OUT);
			case SUCCESS -> {
				if (result.remaining() <= 0) {
					markSoldOut(dealId);
				}
			}
		}
		return new PurchaseResponse(dealId, userId, result.remaining(), result.bought());
	}

	/**
	 * 마지막 재고를 판 요청이 DB 를 SOLD_OUT 으로 바꾼다. 이후 요청은 Redis 까지 가지 않고 DB 상태에서 끝난다.
	 * 실패해도 구매는 이미 성공했으니 넘어간다 (OPEN 으로 남아도 Redis 가 재고 소진으로 막는다).
	 */
	private void markSoldOut(Long dealId) {
		try {
			if (dealRepository.markSoldOut(dealId, clock.instant()) > 0) {
				log.info("deal sold out id={}", dealId);
			}
		} catch (RuntimeException e) {
			log.warn("mark sold out failed id={} cause={}", dealId, e.toString());
		}
	}
}
