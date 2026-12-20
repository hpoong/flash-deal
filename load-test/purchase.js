// 구매 부하 테스트 — 특가 하나에 동시 사용자 VUS 명이 한꺼번에 산다 (Redis 1번 · 초과 판매).
// setup 에서 특가를 새로 등록하고 즉시 오픈한 뒤, 모든 VU 가 동시에 구매하고, 끝나면 정합성 리포트를 출력한다.
// 구매 성공 = 202 (재고 차감 + 주문 PENDING). order-service 도 떠 있어야 한다.
//
// 실행 (프로젝트 루트):
//   docker compose run --rm k6 run /scripts/purchase.js
//   docker compose run --rm -e TEST_ID=before-redis-1 k6 run /scripts/purchase.js   # deal-service 를 naive 로 띄운 상태
//   docker compose run --rm -e TEST_ID=after-redis-1  k6 run /scripts/purchase.js   # --deal.stock.strategy=lua 로 다시 띄운 뒤
//
// 환경변수
//   TEST_ID         실행 이름. 대시보드에서 Before / After 를 골라 비교한다 (기본 manual)
//   VUS             동시 사용자 수 (기본 1000). VU 마다 X-User-Id = VU 번호
//   ITERATIONS      VU 하나가 구매를 몇 번 시도하나 (기본 1). 2 이상이면 1인 구매 제한도 확인된다
//   QUANTITY        새로 등록할 특가 수량 (기본 100)
//   PER_USER_LIMIT  1인 구매 제한 (기본 1)
//   DEAL_ID         이미 열린 특가로 하려면 지정. 지정하면 등록 · 오픈을 건너뛴다
//   IDEMPOTENCY     1 이면 구매마다 Idempotency-Key 를 보낸다 (기본 1). 0 이면 보내지 않는다
//   ADMIN_URL       deal-service 직접 주소 (기본 http://host.docker.internal:7001). /admin/** 는 Gateway 를 안 거친다
import http from 'k6/http';
import { check, fail } from 'k6';
import { Counter } from 'k6/metrics';

const BASE_URL = __ENV.BASE_URL || 'http://host.docker.internal:7000';
const ADMIN_URL = __ENV.ADMIN_URL || 'http://host.docker.internal:7001';
const VUS = Number(__ENV.VUS || 1000);
const ITERATIONS = Number(__ENV.ITERATIONS || 1);
const QUANTITY = Number(__ENV.QUANTITY || 100);
const PER_USER_LIMIT = Number(__ENV.PER_USER_LIMIT || 1);
const IDEMPOTENCY = (__ENV.IDEMPOTENCY || '1') === '1';

// 결과를 error.code 별로 센다. 성공 수가 QUANTITY 를 넘으면 초과 판매
const purchaseSuccess = new Counter('purchase_success');
const purchaseSoldOut = new Counter('purchase_sold_out');
const purchaseLimitExceeded = new Counter('purchase_limit_exceeded');
const purchaseOrderFailed = new Counter('purchase_order_failed');   // 503 ORDER_SERVICE_UNAVAILABLE (재고는 되돌림)
const purchaseOther = new Counter('purchase_other_error');

// 409(재고 소진 · 제한 초과)는 예상된 실패라 http_req_failed 에 넣지 않는다. 503(주문 실패)은 실패로 센다
http.setResponseCallback(http.expectedStatuses(200, 202, 409));

export const options = {
	tags: { testid: __ENV.TEST_ID || 'manual' },
	scenarios: {
		purchase: {
			// 모든 VU 가 동시에 시작해서 ITERATIONS 번씩 산다 = 오픈 순간 한꺼번에 몰리는 상황
			executor: 'per-vu-iterations',
			vus: VUS,
			iterations: ITERATIONS,
			maxDuration: '2m',
		},
	},
	thresholds: {
		http_req_failed: ['rate<0.01'],   // 5xx · 연결 실패 1% 미만
	},
};

const JSON_HEADERS = { 'Content-Type': 'application/json' };

export function setup() {
	if (__ENV.DEAL_ID) {
		return { dealId: Number(__ENV.DEAL_ID) };
	}
	// 오픈 시각을 1시간 뒤로 잡아 스케줄러가 먼저 열지 않게 하고, 관리 API 로 바로 연다
	const now = Date.now();
	const created = http.post(`${BASE_URL}/api/deals`, JSON.stringify({
		name: `k6 ${__ENV.TEST_ID || 'manual'}`,
		originalPrice: 10000,
		dealPrice: 5000,
		quantity: QUANTITY,
		perUserLimit: PER_USER_LIMIT,
		openAt: new Date(now + 3600 * 1000).toISOString(),
		closeAt: new Date(now + 7200 * 1000).toISOString(),
	}), { headers: JSON_HEADERS, tags: { name: 'setup' } });
	if (created.status !== 200) {
		fail(`특가 등록 실패 status=${created.status} body=${created.body}`);
	}
	const dealId = created.json('data.id');

	const opened = http.post(`${ADMIN_URL}/admin/deals/${dealId}/open`, null, { tags: { name: 'setup' } });
	if (opened.status !== 200) {
		fail(`특가 오픈 실패 status=${opened.status} body=${opened.body}`);
	}
	console.log(`deal ${dealId} opened · quantity=${QUANTITY} · perUserLimit=${PER_USER_LIMIT} · VUS=${VUS}`);
	return { dealId };
}

export default function (data) {
	const headers = { 'X-User-Id': String(__VU) };
	if (IDEMPOTENCY) {
		// 구매 시도마다 새 키. 같은 시도를 재시도할 때만 같은 키를 쓴다 (이 스크립트는 재시도하지 않는다)
		headers['Idempotency-Key'] = `${data.dealId}-${__VU}-${__ITER}`;
	}
	const res = http.post(`${BASE_URL}/api/deals/${data.dealId}/purchase`, null, {
		headers,
		tags: { name: '/api/deals/{id}/purchase' },
	});

	if (res.status === 202) {
		purchaseSuccess.add(1);
		return;
	}
	const code = res.status === 409 || res.status === 503 ? res.json('error.code') : null;
	if (code === 'DEAL_SOLD_OUT') {
		purchaseSoldOut.add(1);
	} else if (code === 'PURCHASE_LIMIT_EXCEEDED') {
		purchaseLimitExceeded.add(1);
	} else if (code === 'ORDER_SERVICE_UNAVAILABLE') {
		purchaseOrderFailed.add(1);
	} else {
		purchaseOther.add(1);
		check(res, { 'expected status': () => false });
	}
}

export function teardown(data) {
	const res = http.get(`${ADMIN_URL}/admin/deals/${data.dealId}/consistency`, { tags: { name: 'teardown' } });
	console.log(`정합성 리포트 deal ${data.dealId}: ${res.body}`);
	const report = res.json('data');
	if (report && report.oversoldCount > 0) {
		console.warn(`초과 판매 ${report.oversoldCount}개 (남은 재고 ${report.remainingStock})`);
	}
	if (report && report.phantomCount !== null && report.phantomCount !== 0) {
		console.warn(`차감 수 ${report.decrementedCount} ≠ 주문 수 ${report.orderCount} (유령 차감 ${report.phantomCount})`);
	}
}
