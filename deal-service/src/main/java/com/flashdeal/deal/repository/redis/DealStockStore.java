package com.flashdeal.deal.repository.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis 의 남은 재고. 키 {@code deal:stock:<dealId>} (값은 숫자 문자열).
 * 3단계에서 차감(naive · lua)을 여기에 추가한다.
 * Redis 15번(Cluster CROSSSLOT)을 재현하려고 키에 hash tag(중괄호)를 넣지 않는다.
 */
@Component
@RequiredArgsConstructor
public class DealStockStore {

	private static final String STOCK_KEY_PREFIX = "deal:stock:";

	private final StringRedisTemplate redis;

	/**
	 * 오픈할 때 재고를 적재한다. 키가 이미 있으면 덮어쓰지 않는다 (SET NX).
	 * 오픈이 재시도돼도(DB 커밋 실패 → 다음 스케줄 실행) 이미 팔린 재고를 다시 채우지 않는다.
	 */
	public void load(Long dealId, int quantity) {
		redis.opsForValue().setIfAbsent(stockKey(dealId), String.valueOf(quantity));
	}

	/** 남은 재고. 아직 오픈 전이라 키가 없으면 null */
	public Integer get(Long dealId) {
		String value = redis.opsForValue().get(stockKey(dealId));
		return value != null ? Integer.valueOf(value) : null;
	}

	static String stockKey(Long dealId) {
		return STOCK_KEY_PREFIX + dealId;
	}
}
