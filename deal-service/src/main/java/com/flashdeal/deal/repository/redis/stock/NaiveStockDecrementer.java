package com.flashdeal.deal.repository.redis.stock;

import com.flashdeal.deal.repository.redis.DealRedisKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Component;

/**
 * Before · 일부러 순진한 구현. GET 으로 확인하고 DECR · INCR 을 따로 보낸다.
 * 명령 하나하나는 원자적이지만 "확인 → 차감" 사이에 다른 요청이 끼어든다.
 * 남은 재고 1개를 1000명이 동시에 GET 하면 모두 "1" 을 보고 모두 DECR → 재고가 음수 = 초과 판매 (Redis 1번).
 * 1인 구매 제한도 같은 이유로 뚫린다 (같은 사용자가 동시에 여러 번 사면).
 */
@Component
@ConditionalOnProperty(name = "deal.stock.strategy", havingValue = "naive", matchIfMissing = true)
@RequiredArgsConstructor
public class NaiveStockDecrementer implements StockDecrementer {

	private final StringRedisTemplate redis;

	@Override
	public DecrementResult decrement(Long dealId, Long userId, int perUserLimit) {
		ValueOperations<String, String> ops = redis.opsForValue();
		String stockKey = DealRedisKeys.stock(dealId);
		String boughtKey = DealRedisKeys.bought(dealId, userId);

		String stock = ops.get(stockKey);
		if (stock == null) {
			return DecrementResult.notLoaded();
		}
		String boughtValue = ops.get(boughtKey);
		long bought = boughtValue != null ? Long.parseLong(boughtValue) : 0;
		if (bought >= perUserLimit) {
			return new DecrementResult(DecrementResult.Outcome.LIMIT_EXCEEDED, Long.parseLong(stock), bought);
		}
		if (Long.parseLong(stock) <= 0) {
			return new DecrementResult(DecrementResult.Outcome.SOLD_OUT, Long.parseLong(stock), bought);
		}

		// ← 여기서 다른 요청들이 같은 "남은 재고"를 보고 들어온다
		Long remaining = ops.decrement(stockKey);
		Long newBought = ops.increment(boughtKey);
		return new DecrementResult(DecrementResult.Outcome.SUCCESS, remaining, newBought);
	}
}
