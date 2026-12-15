package com.flashdeal.deal.repository.redis.stock;

/**
 * 구매 1건의 Redis 처리 = 1인 구매 제한 확인 → 재고 확인 → 재고 차감 + 구매 수 증가.
 * 구현은 설정 {@code deal.stock.strategy} 로 고른다 (바꾸면 재시작).
 * <ul>
 *   <li>{@code naive} (기본, Before) · {@link NaiveStockDecrementer} — 명령을 하나씩 보낸다. 동시 요청에서 초과 판매</li>
 *   <li>{@code lua} (After) · {@link LuaStockDecrementer} — Lua 스크립트 하나로 원자 실행</li>
 * </ul>
 */
public interface StockDecrementer {

	DecrementResult decrement(Long dealId, Long userId, int perUserLimit);
}
