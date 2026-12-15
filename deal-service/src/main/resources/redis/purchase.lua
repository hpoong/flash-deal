-- 구매 1건 = 1인 구매 제한 확인 + 재고 확인 + 차감을 한 번에 실행한다 (lua 전략).
-- Redis 는 스크립트 하나를 끝날 때까지 다른 명령 없이 실행하므로, 확인과 차감 사이에 다른 요청이 끼어들 수 없다.
--
-- KEYS[1] 재고           deal:stock:<dealId>
-- KEYS[2] 1인 구매 수    deal:bought:<dealId>:<userId>
-- ARGV[1] 1인 구매 제한
--
-- 반환 { 결과, 남은 재고, 이 사용자의 구매 수 }
--   결과  1 성공 · 0 재고 소진 · -1 1인 제한 초과 · -2 재고 키 없음(오픈 전 · 유실)
--
-- 두 키에 hash tag({dealId})가 없다. Cluster 에서는 CROSSSLOT 이 나는데, Redis 15번 실험에서 일부러 재현한다.

local stock = redis.call('GET', KEYS[1])
if not stock then
  return { -2, 0, 0 }
end
stock = tonumber(stock)

local bought = tonumber(redis.call('GET', KEYS[2]) or '0')
if bought >= tonumber(ARGV[1]) then
  return { -1, stock, bought }
end

if stock <= 0 then
  return { 0, stock, bought }
end

local remaining = redis.call('DECR', KEYS[1])
local newBought = redis.call('INCR', KEYS[2])
return { 1, remaining, newBought }
