package com.flashdeal.deal.repository.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis 의 남은 재고 적재 · 조회. 키 {@code deal:stock:<dealId>} (값은 숫자 문자열).
 * 구매 차감은 {@link com.flashdeal.deal.repository.redis.stock.StockDecrementer} 가 한다.
 */
@Component
@RequiredArgsConstructor
public class DealStockStore {

	private final StringRedisTemplate redis;

	/**
	 * 오픈할 때 재고를 적재한다. 키가 이미 있으면 덮어쓰지 않는다 (SET NX).
	 * 오픈이 재시도돼도(DB 커밋 실패 → 다음 스케줄 실행) 이미 팔린 재고를 다시 채우지 않는다.
	 */
	public void load(Long dealId, int quantity) {
		redis.opsForValue().setIfAbsent(DealRedisKeys.stock(dealId), String.valueOf(quantity));
	}

	/** 남은 재고. 아직 오픈 전이라 키가 없으면 null. naive 전략에서 초과 판매되면 음수 */
	public Integer get(Long dealId) {
		String value = redis.opsForValue().get(DealRedisKeys.stock(dealId));
		return value != null ? Integer.valueOf(value) : null;
	}

	/**
	 * 구매 1건을 되돌린다 = 재고 +1 · 이 사용자의 구매 수 −1. 주문 생성이 실패했을 때 부른다 (best-effort).
	 * 두 명령을 따로 보낸다. 중간에 실패하면 한쪽만 되돌아가고, 재고 쪽이 실패하면 유령 차감으로 남는다 (Redis 13번).
	 * 같은 구매를 두 번 되돌리지 않는다는 보장도 없다 — 주문ID 원장으로 막는 것은 Redis 12번(15번 실험)이다.
	 */
	public void restore(Long dealId, Long userId) {
		redis.opsForValue().increment(DealRedisKeys.stock(dealId));
		redis.opsForValue().decrement(DealRedisKeys.bought(dealId, userId));
	}
}
