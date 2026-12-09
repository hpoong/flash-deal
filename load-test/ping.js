// 부하 테스트 기본 스크립트 — Gateway 를 거쳐 한 경로를 계속 호출한다.
// 결과는 Prometheus 로 보내져 Grafana "부하 테스트" 대시보드에 그려진다.
//
// 실행 (프로젝트 루트):
//   docker compose run --rm k6 run /scripts/ping.js
//   docker compose run --rm -e TEST_ID=before-redis-7 -e VUS=100 -e DURATION=2m k6 run /scripts/ping.js
//
// 환경변수
//   TEST_ID      실행 이름. 대시보드에서 Before / After 를 골라 비교한다 (기본 manual)
//   TARGET_PATH  호출할 경로 (기본 /api/deals/ping)
//   VUS          동시 사용자 수 (기본 50)
//   DURATION     최대 부하 유지 시간 (기본 1m)
import http from 'k6/http';
import { check } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://host.docker.internal:7000';
const TARGET_PATH = __ENV.TARGET_PATH || '/api/deals/ping';
const VUS = Number(__ENV.VUS || 50);

export const options = {
	// 모든 지표에 testid 를 붙여 실행끼리 구분한다
	tags: { testid: __ENV.TEST_ID || 'manual' },
	scenarios: {
		load: {
			executor: 'ramping-vus',
			startVUs: 0,
			stages: [
				{ duration: '30s', target: VUS },                    // 서서히 올린다
				{ duration: __ENV.DURATION || '1m', target: VUS },  // 유지
				{ duration: '10s', target: 0 },                      // 내린다
			],
		},
	},
	// 통과 기준 — 넘으면 k6 가 실패(exit 99)로 끝난다. 실험마다 기준이 다르면 바꾼다
	thresholds: {
		http_req_failed: ['rate<0.01'],     // 에러율 1% 미만
		http_req_duration: ['p(99)<500'],   // p99 500ms 미만
	},
};

export default function () {
	const res = http.get(`${BASE_URL}${TARGET_PATH}`, { tags: { name: TARGET_PATH } });
	check(res, { 'status 200': (r) => r.status === 200 });
}
