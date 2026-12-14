-- 특가 상품 원본. 재고 수량(quantity)은 등록 시 총수량이고, 남은 재고는 Redis(deal:stock:<id>)가 가진다
CREATE TABLE deal (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    original_price INTEGER      NOT NULL,
    deal_price     INTEGER      NOT NULL,
    quantity       INTEGER      NOT NULL,
    per_user_limit INTEGER      NOT NULL,
    open_at        TIMESTAMPTZ  NOT NULL,   -- 오픈 예정 시각. 오픈되면 실제 오픈 시각으로 바뀐다
    close_at       TIMESTAMPTZ  NOT NULL,
    status         VARCHAR(20)  NOT NULL,   -- SCHEDULED · OPEN · SOLD_OUT · CLOSED
    created_at     TIMESTAMPTZ  NOT NULL,
    updated_at     TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_deal_price CHECK (deal_price >= 0 AND deal_price <= original_price),
    CONSTRAINT ck_deal_quantity CHECK (quantity > 0),
    CONSTRAINT ck_deal_per_user_limit CHECK (per_user_limit > 0),
    CONSTRAINT ck_deal_period CHECK (open_at < close_at)
);

-- 스케줄러가 1초마다 "오픈할 특가"를 찾는다 (status = SCHEDULED AND open_at <= now)
CREATE INDEX ix_deal_status_open_at ON deal (status, open_at);
