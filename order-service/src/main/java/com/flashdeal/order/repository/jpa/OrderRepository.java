package com.flashdeal.order.repository.jpa;

import java.util.List;
import java.util.Optional;

import com.flashdeal.order.domain.Order;
import com.flashdeal.order.domain.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

	Optional<Order> findByIdempotencyKey(String idempotencyKey);

	/** 특가 하나의 상태별 주문 수. 주문이 없는 상태는 결과에 없다 */
	@Query("select o.status as status, count(o) as count from Orders o where o.dealId = :dealId group by o.status")
	List<StatusCount> countByStatus(@Param("dealId") Long dealId);

	interface StatusCount {

		OrderStatus getStatus();

		long getCount();
	}
}
