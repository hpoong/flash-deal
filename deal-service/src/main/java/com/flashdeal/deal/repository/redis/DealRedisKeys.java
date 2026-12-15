package com.flashdeal.deal.repository.redis;

/**
 * deal-service 가 쓰는 Redis 키. 키 이름은 여기서만 만든다.
 * Redis 15번(Cluster CROSSSLOT)을 재현하려고 hash tag(중괄호)를 넣지 않는다.
 */
public final class DealRedisKeys {

	private DealRedisKeys() {
	}

	/** 남은 재고. 예: {@code deal:stock:1} = "73" */
	public static String stock(Long dealId) {
		return "deal:stock:" + dealId;
	}

	/** 한 사용자가 이 특가를 산 개수 (1인 구매 제한용). 예: {@code deal:bought:1:7} = "1" */
	public static String bought(Long dealId, Long userId) {
		return "deal:bought:" + dealId + ":" + userId;
	}
}
