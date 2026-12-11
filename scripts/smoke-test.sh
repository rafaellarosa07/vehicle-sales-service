#!/usr/bin/env bash
# Smoke test do serviço de vendas isolado: sincroniza veículo (rota interna), lista, compra e confirma pagamento.
# Uso: SALES_URL=http://localhost:8081 INTERNAL_API_TOKEN=<token> ./scripts/smoke-test.sh
set -euo pipefail

SALES_URL="${SALES_URL:-http://localhost:8081}"
TOKEN="${INTERNAL_API_TOKEN:-}"

PY=python3
"$PY" -c '' >/dev/null 2>&1 || PY=python

step() { printf '\n\033[1;34m==> %s\033[0m\n' "$*"; }
fail() { printf '\033[1;31mFALHOU: %s\033[0m\n' "$*"; exit 1; }
jget() { "$PY" -c 'import sys, json; print(json.load(sys.stdin)[sys.argv[1]])' "$1"; }
jhas_id() {
  "$PY" -c 'import sys, json; sys.exit(0 if any(i["id"] == sys.argv[1] for i in json.load(sys.stdin)) else 1)' "$1"
}

# call EXPECTED_STATUS METHOD URL [BODY] -> corpo da resposta em $BODY
call() {
  local expected=$1 method=$2 url=$3 data=${4:-}
  local args=(-sS -w '\n%{http_code}' -X "$method" "$url" -H 'Content-Type: application/json' -H "X-Internal-Token: $TOKEN")
  [[ -n "$data" ]] && args+=(-d "$data")
  local out status
  out=$(curl "${args[@]}")
  status=$(tail -n1 <<<"$out")
  BODY=$(sed '$d' <<<"$out")
  echo "    $method $url -> HTTP $status"
  [[ "$status" == "$expected" ]] || { echo "$BODY"; fail "$method $url retornou $status (esperado $expected)"; }
}

VEHICLE_ID=$("$PY" -c 'import uuid; print(uuid.uuid4())')

step "Health check"
call 200 GET "$SALES_URL/actuator/health"

step "Sincroniza veículo $VEHICLE_ID (rota interna)"
call 201 PUT "$SALES_URL/internal/vehicles/$VEHICLE_ID" \
  '{"brand":"Volkswagen","model":"Gol","year":2020,"color":"Branco","price":45000}'

step "Lista veículos à venda"
call 200 GET "$SALES_URL/vehicles/available"
jhas_id "$VEHICLE_ID" <<<"$BODY" || fail "veículo não aparece na listagem à venda"

step "Efetua a compra"
call 201 POST "$SALES_URL/sales" "{\"vehicleId\":\"$VEHICLE_ID\",\"buyerCpf\":\"529.982.247-25\"}"
PAYMENT_CODE=$(jget paymentCode <<<"$BODY")

step "Confirma pagamento $PAYMENT_CODE (rota interna)"
call 200 POST "$SALES_URL/internal/payments/$PAYMENT_CODE" '{"status":"PAID"}'

step "Lista veículos vendidos"
call 200 GET "$SALES_URL/vehicles/sold"
jhas_id "$VEHICLE_ID" <<<"$BODY" || fail "veículo não aparece na listagem de vendidos"

printf '\n\033[1;32mSmoke test OK\033[0m\n'
