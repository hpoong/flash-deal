package com.flashdeal.deal.app.deal.service;

import java.time.Clock;

import com.flashdeal.common.error.BusinessException;
import com.flashdeal.deal.app.deal.dto.PurchaseResponse;
import com.flashdeal.deal.app.deal.error.DealErrorCode;
import com.flashdeal.deal.client.order.CreateOrderRequest;
import com.flashdeal.deal.client.order.OrderClient;
import com.flashdeal.deal.client.order.OrderResult;
import com.flashdeal.deal.domain.Deal;
import com.flashdeal.deal.domain.DealStatus;
import com.flashdeal.deal.repository.jpa.DealRepository;
import com.flashdeal.deal.repository.redis.DealStockStore;
import com.flashdeal.deal.repository.redis.PurchaseIdempotencyStore;
import com.flashdeal.deal.repository.redis.stock.DecrementResult;
import com.flashdeal.deal.repository.redis.stock.StockDecrementer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

/**
 * 구매 = 상태 확인(DB) → 1인 제한 확인 · 재고 차감(Redis) → 주문 생성(order-service HTTP).
 * <p>
 * 트랜잭션을 걸지 않는다. Redis · order 를 부르는 동안 DB 커넥션을 붙잡지 않으려고. 상태 조회는 짧은 읽기 하나로 끝난다.
 * 차감 방식은 {@code deal.stock.strategy} (naive · lua) 로 고른다.
 * <p>
 * 주문 생성이 실패하면 그 자리에서 재고를 되돌린다 (best-effort). 되돌리기도 실패하면 유령 차감(재고만 깎이고 주문 없음)이 남는다.
 * 응답 대기 시간이 지난 경우엔 order 가 주문을 이미 만들었을 수 있다 — 그러면 반대로 재고 없는 주문이 남는다 (Redis 12 · 13번).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PurchaseService {

	/** 구매 1건 = 1개. 수량을 고르는 기능은 없다 */
	private static final int QUANTITY = 1;

	private final DealRepository dealRepository;
	private final StockDecrementer stockDecrementer;
	private final DealStockStore stockStore;
	private final OrderClient orderClient;
	private final PurchaseIdempotencyStore idempotencyStore;
	private final Clock clock;

	/**
	 * @param idempotencyKey 없으면(null) 멱등 처리를 하지 않는다 — 같은 요청을 두 번 보내면 두 번 산다.
	 *                       있으면 같은 키의 두 번째 요청은 처리하지 않고 첫 번째 결과를 돌려준다
	 */
	public PurchaseResponse purchase(Long dealId, Long userId, String idempotencyKey) {
		if (idempotencyKey == null) {
			return doPurchase(dealId, userId, null);
		}
		if (!idempotencyStore.tryStart(userId, idempotencyKey)) {
			return replay(dealId, userId, idempotencyKey);
		}

		PurchaseResponse response;
		try {
			response = doPurchase(dealId, userId, idempotencyKey);
		} catch (RuntimeException e) {
			releaseQuietly(userId, idempotencyKey);
			throw e;
		}
		completeQuietly(userId, idempotencyKey, response);
		return response;
	}

	private PurchaseResponse doPurchase(Long dealId, Long userId, String idempotencyKey) {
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
				// 아래에서 주문을 만든다
			}
		}

		OrderResult order = createOrder(deal, userId, idempotencyKey);
		// 주문까지 성공한 뒤에 SOLD_OUT 으로 바꾼다. 주문이 실패해 재고를 되돌렸는데 SOLD_OUT 으로 남으면 아무도 못 산다
		if (result.remaining() <= 0) {
			markSoldOut(dealId);
		}
		return new PurchaseResponse(dealId, userId, order.id(), order.status(), result.remaining(), result.bought());
	}

	/** 실패하면 차감한 재고를 되돌리고 {@code ORDER_SERVICE_UNAVAILABLE} (503) */
	private OrderResult createOrder(Deal deal, Long userId, String idempotencyKey) {
		CreateOrderRequest request = new CreateOrderRequest(deal.getId(), userId, QUANTITY,
				(long) deal.getDealPrice() * QUANTITY);
		try {
			return orderClient.create(request, idempotencyKey);
		} catch (RestClientException e) {
			log.warn("order create failed — restoring stock dealId={} userId={} cause={}", deal.getId(), userId,
					e.toString());
			restoreQuietly(deal.getId(), userId);
			throw new BusinessException(DealErrorCode.ORDER_SERVICE_UNAVAILABLE, "주문을 만들지 못했습니다. 잠시 후 다시 시도하세요");
		}
	}

	private PurchaseResponse replay(Long dealId, Long userId, String idempotencyKey) {
		PurchaseResponse stored = idempotencyStore.findResult(userId, idempotencyKey)
				.orElseThrow(() -> new BusinessException(DealErrorCode.IDEMPOTENCY_CONFLICT,
						"같은 Idempotency-Key 의 요청이 처리 중입니다"));
		if (!stored.dealId().equals(dealId)) {
			throw new BusinessException(DealErrorCode.IDEMPOTENCY_CONFLICT,
					"이 Idempotency-Key 는 다른 특가 구매에 쓰였습니다. dealId=" + stored.dealId());
		}
		return stored;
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

	/** 되돌리기 실패는 응답을 바꾸지 않는다 (주문 실패 503 은 그대로). 이 로그 수가 유령 차감 수다 */
	private void restoreQuietly(Long dealId, Long userId) {
		try {
			stockStore.restore(dealId, userId);
		} catch (RuntimeException e) {
			log.error("stock restore failed — phantom decrement dealId={} userId={} cause={}", dealId, userId,
					e.toString());
		}
	}

	/** 결과 저장이 실패해도 구매는 성공이다. 같은 키로 다시 오면 TTL 만료 후 한 번 더 처리될 수 있다 */
	private void completeQuietly(Long userId, String idempotencyKey, PurchaseResponse response) {
		try {
			idempotencyStore.complete(userId, idempotencyKey, response);
		} catch (RuntimeException e) {
			log.warn("idempotency result save failed userId={} cause={}", userId, e.toString());
		}
	}

	private void releaseQuietly(Long userId, String idempotencyKey) {
		try {
			idempotencyStore.release(userId, idempotencyKey);
		} catch (RuntimeException e) {
			log.warn("idempotency key release failed userId={} cause={}", userId, e.toString());
		}
	}
}
