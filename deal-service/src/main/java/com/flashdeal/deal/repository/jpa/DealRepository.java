package com.flashdeal.deal.repository.jpa;

import java.time.Instant;
import java.util.List;

import com.flashdeal.deal.domain.Deal;
import com.flashdeal.deal.domain.DealStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface DealRepository extends JpaRepository<Deal, Long> {

	List<Deal> findAllByOrderByOpenAtDesc();

	List<Deal> findAllByStatusOrderByOpenAtDesc(DealStatus status);

	/** 오픈 시각이 됐고 아직 마감 전인 특가 (스케줄러용) */
	@Query("select d.id from Deal d where d.status = com.flashdeal.deal.domain.DealStatus.SCHEDULED and d.openAt <= :now and d.closeAt > :now")
	List<Long> findIdsToOpen(@Param("now") Instant now);

	/**
	 * SCHEDULED 이고 마감 전인 특가만 OPEN 으로 바꾼다. 바뀐 행 수(0 또는 1)를 돌려준다.
	 * open_at 은 실제 오픈 시각으로 덮어쓴다 (관리 API 로 예정보다 일찍 열 수 있다).
	 */
	@Modifying(clearAutomatically = true)
	@Query("""
			update Deal d set d.status = com.flashdeal.deal.domain.DealStatus.OPEN, d.openAt = :now, d.updatedAt = :now
			where d.id = :id and d.status = com.flashdeal.deal.domain.DealStatus.SCHEDULED and d.closeAt > :now""")
	int markOpen(@Param("id") Long id, @Param("now") Instant now);

	/**
	 * 재고를 다 판 특가를 SOLD_OUT 으로. OPEN 인 것만 바꿔서 여러 요청이 동시에 불러도 한 번만 바뀐다.
	 * 구매는 트랜잭션 없이 돌아서 이 메서드가 직접 트랜잭션을 연다.
	 */
	@Transactional
	@Modifying(clearAutomatically = true)
	@Query("""
			update Deal d set d.status = com.flashdeal.deal.domain.DealStatus.SOLD_OUT, d.updatedAt = :now
			where d.id = :id and d.status = com.flashdeal.deal.domain.DealStatus.OPEN""")
	int markSoldOut(@Param("id") Long id, @Param("now") Instant now);

	/** 마감 시각이 지난 특가를 한 번에 CLOSED 로 바꾼다. 바뀐 행 수를 돌려준다 */
	@Modifying(clearAutomatically = true)
	@Query("""
			update Deal d set d.status = com.flashdeal.deal.domain.DealStatus.CLOSED, d.updatedAt = :now
			where d.status <> com.flashdeal.deal.domain.DealStatus.CLOSED and d.closeAt <= :now""")
	int closeExpired(@Param("now") Instant now);
}
