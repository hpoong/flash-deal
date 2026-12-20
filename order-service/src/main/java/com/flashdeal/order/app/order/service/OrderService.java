package com.flashdeal.order.app.order.service;

import java.time.Clock;
import java.util.Optional;

import com.flashdeal.common.error.BusinessException;
import com.flashdeal.order.app.order.dto.CreateOrderRequest;
import com.flashdeal.order.app.order.dto.CreateOrderResult;
import com.flashdeal.order.app.order.dto.OrderResponse;
import com.flashdeal.order.app.order.dto.OrderStatsResponse;
import com.flashdeal.order.app.order.error.OrderErrorCode;
import com.flashdeal.order.domain.Order;
import com.flashdeal.order.event.OrderCreatedEvent;
import com.flashdeal.order.event.OrderEventPublisher;
import com.flashdeal.order.repository.jpa.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 주문 생성 · 조회.
 * <p>
 * 생성 순서 = 저장(트랜잭션 커밋) → {@code order.created} 발행. 발행은 트랜잭션 밖이라 커밋된 주문만 나간다.
 * 대신 커밋과 발행 사이에 실패하면 메시지가 사라진다 (Before · RabbitMQ 1번에서 Outbox 로 바꾼다).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

	private final OrderRepository orderRepository;
	private final OrderEventPublisher eventPublisher;
	private final TransactionTemplate transactionTemplate;
	private final Clock clock;

	/**
	 * PENDING 주문을 만든다. {@code idempotencyKey} 가 있으면 같은 키로 이미 만든 주문을 그대로 돌려준다 (새로 만들지 않고 발행도 안 한다).
	 * 같은 키가 동시에 두 번 오면 하나는 UNIQUE 제약에 걸리고, 그쪽은 먼저 저장된 주문을 돌려준다.
	 */
	public CreateOrderResult create(CreateOrderRequest request, String idempotencyKey) {
		if (idempotencyKey != null) {
			Optional<Order> existing = orderRepository.findByIdempotencyKey(idempotencyKey);
			if (existing.isPresent()) {
				return replay(existing.get());
			}
		}

		Order order;
		try {
			order = transactionTemplate.execute(status -> orderRepository.save(Order.create(request.dealId(),
					request.userId(), request.quantity(), request.amount(), idempotencyKey, clock.instant())));
		} catch (DataIntegrityViolationException e) {
			if (idempotencyKey == null) {
				throw e;
			}
			return replay(orderRepository.findByIdempotencyKey(idempotencyKey).orElseThrow(() -> e));
		}

		log.info("order created id={} dealId={} userId={}", order.getId(), order.getDealId(), order.getUserId());
		eventPublisher.publishCreated(OrderCreatedEvent.of(order));
		return new CreateOrderResult(OrderResponse.of(order), true);
	}

	@Transactional(readOnly = true)
	public OrderResponse get(Long id) {
		return orderRepository.findById(id)
				.map(OrderResponse::of)
				.orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND, "주문이 없습니다. id=" + id));
	}

	@Transactional(readOnly = true)
	public OrderStatsResponse stats(Long dealId) {
		return OrderStatsResponse.of(dealId, orderRepository.countByStatus(dealId));
	}

	private CreateOrderResult replay(Order order) {
		log.info("order replayed by idempotency key id={}", order.getId());
		return new CreateOrderResult(OrderResponse.of(order), false);
	}
}
