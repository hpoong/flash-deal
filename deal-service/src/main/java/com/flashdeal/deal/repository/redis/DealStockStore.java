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
}
