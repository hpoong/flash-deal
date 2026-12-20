-- 주문. deal-service 가 재고를 차감한 뒤 POST /internal/orders 로 만든다 (PENDING).
-- 결제 결과에 따라 PAID / CANCELLED 로 바뀐다 (6단계). 나중에 EXPIRED 가 추가된다 (RabbitMQ 9번 Saga 타임아웃)
CREATE TABLE orders (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    deal_id         BIGINT       NOT NULL,   -- deal 스키마의 특가 id. 서비스 간 DB 분리라 FK 는 걸지 않는다
    user_id         BIGINT       NOT NULL,
    quantity        INTEGER      NOT NULL,
    amount          BIGINT       NOT NULL,   -- 결제 금액 = 특가 × 수량
    status          VARCHAR(20)  NOT NULL,   -- PENDING · PAID · CANCELLED
    version         BIGINT       NOT NULL,   -- 낙관적 락 · 상태 전환 조건부 UPDATE 용 (RabbitMQ 6번 순서 역전)
    idempotency_key VARCHAR(100),            -- 구매 요청의 Idempotency-Key. 같은 키로 두 번 와도 주문은 1건
    created_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_orders_quantity CHECK (quantity > 0),
    CONSTRAINT ck_orders_amount CHECK (amount >= 0),
    CONSTRAINT ck_orders_status CHECK (status IN ('PENDING', 'PAID', 'CANCELLED')),
    CONSTRAINT uk_orders_idempotency_key UNIQUE (idempotency_key)   -- NULL 은 여러 개 허용 (키 없이 온 요청)
);

-- 정합성 리포트의 특가별 주문 통계 (GET /internal/orders/stats?dealId=)
CREATE INDEX ix_orders_deal_id_status ON orders (deal_id, status);
