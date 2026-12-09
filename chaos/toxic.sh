#!/usr/bin/env bash
# Toxiproxy 고장 주입 — 서비스를 chaos 프로필로 띄웠을 때만 통로(Toxiproxy)를 거친다.
#
#   ./chaos/toxic.sh list                       통로 목록 · 걸려 있는 고장
#   ./chaos/toxic.sh latency redis 2000         응답을 2000ms 늦춘다 (jitter 는 4번째 인자, 기본 0)
#   ./chaos/toxic.sh timeout redis 0            응답을 버린다 (0 = 연결을 닫지 않고 계속 붙잡음)
#   ./chaos/toxic.sh reset-peer redis           연결을 끊어 버린다 (Connection reset)
#   ./chaos/toxic.sh bandwidth redis 10         초당 10KB 로 제한
#   ./chaos/toxic.sh down redis                 통로를 닫는다 (완전 다운)
#   ./chaos/toxic.sh up redis                   통로를 다시 연다
#   ./chaos/toxic.sh clear redis                그 통로의 고장만 제거
#   ./chaos/toxic.sh reset                      모든 고장 제거 · 모든 통로 열기
#
# 통로 이름: redis · deal-service · order-service · payment-service (chaos/toxiproxy.json)
set -euo pipefail
API=${TOXIPROXY_API:-http://localhost:8474}

add() { # $1=proxy $2=type $3=attributes(json)
  curl -sf -X POST "$API/proxies/$1/toxics" -H 'Content-Type: application/json' \
    -d "{\"name\":\"$2\",\"type\":\"$2\",\"stream\":\"downstream\",\"attributes\":$3}" >/dev/null
  echo "[$1] $2 $3"
}

case "${1:-}" in
  list)       curl -sf "$API/proxies" | python3 -c '
import sys, json
for name, p in sorted(json.load(sys.stdin).items()):
    toxics = ", ".join("%s %s" % (t["type"], t["attributes"]) for t in p["toxics"]) or "없음"
    state = "열림" if p["enabled"] else "닫힘"
    print("%-16s %14s → %-28s %s · 고장: %s" % (name, p["listen"], p["upstream"], state, toxics))' ;;
  latency)    add "$2" latency "{\"latency\":$3,\"jitter\":${4:-0}}" ;;
  timeout)    add "$2" timeout "{\"timeout\":${3:-0}}" ;;
  reset-peer) add "$2" reset_peer "{\"timeout\":0}" ;;
  bandwidth)  add "$2" bandwidth "{\"rate\":$3}" ;;
  down)       curl -sf -X POST "$API/proxies/$2" -d '{"enabled":false}' >/dev/null && echo "[$2] 닫힘" ;;
  up)         curl -sf -X POST "$API/proxies/$2" -d '{"enabled":true}'  >/dev/null && echo "[$2] 열림" ;;
  clear)      for t in $(curl -sf "$API/proxies/$2/toxics" | python3 -c 'import sys,json; print(" ".join(t["name"] for t in json.load(sys.stdin)))'); do
                curl -sf -X DELETE "$API/proxies/$2/toxics/$t" >/dev/null; done; echo "[$2] 고장 제거" ;;
  reset)      curl -sf -X POST "$API/reset" >/dev/null && echo "모든 고장 제거 · 모든 통로 열림" ;;
  *)          sed -n '2,15p' "$0"; exit 1 ;;
esac
