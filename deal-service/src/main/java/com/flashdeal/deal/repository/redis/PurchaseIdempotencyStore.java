package com.flashdeal.deal.repository.redis;

import java.time.Duration;
import java.util.Optional;

import com.flashdeal.deal.app.deal.dto.PurchaseResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * 구매 API 멱등성 (Idempotency-Key). 키 {@code deal:idempotency:<userId>:<key>}
 * <ol>
 *   <li>처음 보는 키 → {@code SET NX "PROCESSING"} (짧은 TTL) 를 잡은 요청만 구매를 처리한다</li>
 *   <li>성공하면 결과 JSON 으로 덮어쓴다 (긴 TTL). 같은 키가 다시 오면 저장된 결과를 그대로 돌려준다</li>
 *   <li>실패하면 키를 지운다. 같은 키로 다시 시도할 수 있다 (재고 소진 등은 다시 해도 같은 실패가 난다)</li>
 * </ol>
 * 처리 중 TTL 은 서버가 처리 도중 죽었을 때 키가 영원히 PROCESSING 으로 남지 않게 하는 안전장치다.
 * order 호출 응답 대기보다 길어야 한다 (짧으면 처리 중에 키가 풀려 같은 키가 한 번 더 처리된다).
 */
@Component
public class PurchaseIdempotencyStore {

	private static final String PROCESSING = "PROCESSING";

	private final StringRedisTemplate redis;
	private final JsonMapper jsonMapper;
	private final Duration processingTtl;
	private final Duration resultTtl;

	public PurchaseIdempotencyStore(StringRedisTemplate redis, JsonMapper jsonMapper,
			@Value("${deal.idempotency.processing-ttl}") Duration processingTtl,
			@Value("${deal.idempotency.result-ttl}") Duration resultTtl) {
		this.redis = redis;
		this.jsonMapper = jsonMapper;
		this.processingTtl = processingTtl;
		this.resultTtl = resultTtl;
	}

	/** 이 키로 처리를 시작해도 되나. true 면 이 요청이 처리 담당이다 */
	public boolean tryStart(Long userId, String key) {
		return Boolean.TRUE.equals(
				redis.opsForValue().setIfAbsent(DealRedisKeys.idempotency(userId, key), PROCESSING, processingTtl));
	}

	/**
	 * 먼저 온 요청의 결과. 아직 처리 중이거나 그 사이 키가 풀렸으면(실패 · TTL 만료) empty
	 */
	public Optional<PurchaseResponse> findResult(Long userId, String key) {
		String value = redis.opsForValue().get(DealRedisKeys.idempotency(userId, key));
		if (value == null || PROCESSING.equals(value)) {
			return Optional.empty();
		}
		return Optional.of(jsonMapper.readValue(value, PurchaseResponse.class));
	}

	public void complete(Long userId, String key, PurchaseResponse response) {
		redis.opsForValue().set(DealRedisKeys.idempotency(userId, key), jsonMapper.writeValueAsString(response),
				resultTtl);
	}

	public void release(Long userId, String key) {
		redis.delete(DealRedisKeys.idempotency(userId, key));
	}
}
