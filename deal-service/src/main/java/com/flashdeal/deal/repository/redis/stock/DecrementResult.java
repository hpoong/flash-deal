package com.flashdeal.deal.repository.redis.stock;

/**
 * 차감 결과.
 *
 * @param outcome   무엇이 일어났나
 * @param remaining 처리 후 남은 재고 (NOT_LOADED 면 0). naive 에서는 음수가 될 수 있다 = 초과 판매
 * @param bought    처리 후 이 사용자의 구매 수
 */
public record DecrementResult(Outcome outcome, long remaining, long bought) {

	public enum Outcome {
		SUCCESS,
		SOLD_OUT,
		LIMIT_EXCEEDED,
		/** 재고 키가 없다. DB 는 OPEN 인데 Redis 키가 사라졌을 때 (재시작 · 유실) */
		NOT_LOADED
	}

	static DecrementResult notLoaded() {
		return new DecrementResult(Outcome.NOT_LOADED, 0, 0);
	}
}
