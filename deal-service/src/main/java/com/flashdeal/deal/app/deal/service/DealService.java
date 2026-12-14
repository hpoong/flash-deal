package com.flashdeal.deal.app.deal.service;

import java.time.Clock;
import java.util.List;

import com.flashdeal.common.error.BusinessException;
import com.flashdeal.deal.app.deal.dto.CreateDealRequest;
import com.flashdeal.deal.app.deal.dto.DealResponse;
import com.flashdeal.deal.app.deal.dto.DealSummaryResponse;
import com.flashdeal.deal.app.deal.error.DealErrorCode;
import com.flashdeal.deal.domain.Deal;
import com.flashdeal.deal.domain.DealStatus;
import com.flashdeal.deal.repository.jpa.DealRepository;
import com.flashdeal.deal.repository.redis.DealStockStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 특가 등록 · 조회 · 오픈 · 마감. 조회는 캐시 없이 DB 를 직접 읽는다 (캐시는 Redis 2 · 3 · 4 · 5번 실험에서 넣는다).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DealService {

	private final DealRepository dealRepository;
	private final DealStockStore stockStore;
	private final Clock clock;

	@Transactional
	public DealResponse create(CreateDealRequest request) {
		Deal deal = dealRepository.save(Deal.create(request.name(), request.originalPrice(), request.dealPrice(),
				request.quantity(), request.perUserLimit(), request.openAt().toInstant(), request.closeAt().toInstant(),
				clock.instant()));
		return DealResponse.of(deal, null);
	}

	@Transactional(readOnly = true)
	public List<DealSummaryResponse> list(DealStatus status) {
		List<Deal> deals = status != null
				? dealRepository.findAllByStatusOrderByOpenAtDesc(status)
				: dealRepository.findAllByOrderByOpenAtDesc();
		return deals.stream().map(DealSummaryResponse::of).toList();
	}

	/** 상세 + 남은 재고(Redis). 오픈 전이면 남은 재고는 null */
	@Transactional(readOnly = true)
	public DealResponse get(Long id) {
		Deal deal = findDeal(id);
		return DealResponse.of(deal, stockStore.get(id));
	}

	/**
	 * 오픈 = DB 상태 OPEN + Redis 재고 적재. 한 트랜잭션 안에서 DB 를 먼저 바꾸고 Redis 에 적재한다.
	 * <ul>
	 *   <li>Redis 적재가 실패하면 예외로 DB 변경도 롤백 → 다음 스케줄 실행에서 다시 시도</li>
	 *   <li>Redis 적재 후 DB 커밋이 실패하면 재고 키만 남는다 → 다음 시도에서 SET NX 라 그대로 두고 DB 만 바뀐다</li>
	 * </ul>
	 * SCHEDULED 가 아니거나 마감 시각이 지났으면 {@code INVALID_DEAL_STATUS}.
	 */
	@Transactional
	public DealResponse open(Long id) {
		Deal deal = findDeal(id);
		if (dealRepository.markOpen(id, clock.instant()) == 0) {
			throw new BusinessException(DealErrorCode.INVALID_DEAL_STATUS,
					"오픈할 수 없는 특가입니다. status=" + deal.getStatus() + " (SCHEDULED 이고 마감 전이어야 한다)");
		}
		stockStore.load(id, deal.getQuantity());
		log.info("deal opened id={} stock={}", id, deal.getQuantity());
		return DealResponse.of(findDeal(id), stockStore.get(id));
	}

	/** 마감 시각이 지난 특가를 CLOSED 로. Redis 재고 키는 정합성 확인용으로 남겨 둔다 */
	@Transactional
	public int closeExpired() {
		int closed = dealRepository.closeExpired(clock.instant());
		if (closed > 0) {
			log.info("deals closed count={}", closed);
		}
		return closed;
	}

	@Transactional(readOnly = true)
	public List<Long> findIdsToOpen() {
		return dealRepository.findIdsToOpen(clock.instant());
	}

	private Deal findDeal(Long id) {
		return dealRepository.findById(id)
				.orElseThrow(() -> new BusinessException(DealErrorCode.DEAL_NOT_FOUND, "특가가 없습니다. id=" + id));
	}
}
