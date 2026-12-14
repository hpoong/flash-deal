package com.flashdeal.deal.scheduler;

import com.flashdeal.common.error.BusinessException;
import com.flashdeal.deal.app.deal.service.DealService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 1초마다 마감 → 오픈 순서로 처리한다. 마감을 먼저 해야 이미 마감 시각이 지난 특가에 재고를 적재하지 않는다.
 * 인스턴스가 여러 개면 같은 특가를 동시에 열 수 있다. 조건부 UPDATE 라 한 번만 성공하지만,
 * 이 구간을 분산락으로 막는 것은 Redis 6번(분산락 만료) 실험에서 한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DealScheduler {

	private final DealService dealService;

	@Scheduled(fixedDelay = 1000)
	public void run() {
		dealService.closeExpired();
		for (Long id : dealService.findIdsToOpen()) {
			try {
				dealService.open(id);
			} catch (BusinessException e) {
				// 관리 API 가 먼저 열었거나 그 사이 마감됨. 정상이라 넘어간다
			} catch (RuntimeException e) {
				// Redis 장애 등. 롤백됐으니 다음 실행에서 다시 시도한다. 한 특가 때문에 나머지를 멈추지 않는다
				log.warn("deal open failed id={} cause={}", id, e.toString());
			}
		}
	}
}
