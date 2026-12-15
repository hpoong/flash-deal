package com.flashdeal.deal.repository.redis.stock;

import java.util.List;

import com.flashdeal.deal.repository.redis.DealRedisKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/**
 * After · 확인과 차감을 Lua 스크립트(resources/redis/purchase.lua) 하나로 실행한다.
 * Redis 는 스크립트를 끝날 때까지 다른 명령 없이 실행하므로 초과 판매 · 1인 제한 초과가 생기지 않는다.
 * 스크립트는 처음 한 번만 보내고 이후에는 SHA 로 부른다 (EVALSHA, Spring Data Redis 가 처리).
 */
@Component
@ConditionalOnProperty(name = "deal.stock.strategy", havingValue = "lua")
@RequiredArgsConstructor
public class LuaStockDecrementer implements StockDecrementer {

	@SuppressWarnings("rawtypes")
	private static final RedisScript<List> PURCHASE_SCRIPT =
			RedisScript.of(new ClassPathResource("redis/purchase.lua"), List.class);

	private final StringRedisTemplate redis;

	@Override
	@SuppressWarnings("unchecked")
	public DecrementResult decrement(Long dealId, Long userId, int perUserLimit) {
		List<Long> result = redis.execute(PURCHASE_SCRIPT,
				List.of(DealRedisKeys.stock(dealId), DealRedisKeys.bought(dealId, userId)),
				String.valueOf(perUserLimit));
		DecrementResult.Outcome outcome = switch (result.get(0).intValue()) {
			case 1 -> DecrementResult.Outcome.SUCCESS;
			case 0 -> DecrementResult.Outcome.SOLD_OUT;
			case -1 -> DecrementResult.Outcome.LIMIT_EXCEEDED;
			case -2 -> DecrementResult.Outcome.NOT_LOADED;
			default -> throw new IllegalStateException("알 수 없는 purchase.lua 결과: " + result);
		};
		return new DecrementResult(outcome, result.get(1), result.get(2));
	}
}
