#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT"

mvn -q -DskipTests package
mvn -q -pl insightj-cli dependency:copy-dependencies >/dev/null
CP="insightj-cli/target/classes:insightj-core/target/classes:insightj-cli/target/dependency/*"

rm -rf target/insightj demo/target/insightj
PORT="${INSIGHTJ_DEMO_PORT:-18080}"
LOG="/tmp/insightj-demo-smoke-${PORT}.log"
java -jar demo/target/demo-0.1.0-SNAPSHOT.jar --spring.profiles.active=local --server.port="$PORT" >"$LOG" 2>&1 &
PID=$!
cleanup() { kill "$PID" >/dev/null 2>&1 || true; }
trap cleanup EXIT

READY=0
for _ in $(seq 1 120); do
  if curl -fsS "http://localhost:${PORT}/orders?limit=1" >/tmp/insightj-orders-warmup.json 2>/dev/null && python3 -c 'import json,sys; sys.exit(0 if len(json.load(open("/tmp/insightj-orders-warmup.json"))) > 0 else 1)'; then
    READY=1
    break
  fi
  if ! kill -0 "$PID" >/dev/null 2>&1; then
    cat "$LOG"
    exit 1
  fi
  sleep 1
done
if [[ "$READY" != "1" ]]; then
  cat "$LOG"
  echo "Demo did not become ready with seeded orders" >&2
  exit 1
fi

rm -rf target/insightj
curl -fsS "http://localhost:${PORT}/orders?limit=25" >/tmp/insightj-orders.json
curl -fsS "http://localhost:${PORT}/orders-fixed?limit=25" >/tmp/insightj-orders-fixed.json

ORDERS_EVIDENCE="$(find target/insightj -name 'get-orders-*.json' ! -name '*fixed*' -print | head -1)"
FIXED_EVIDENCE="$(find target/insightj -name 'get-orders-fixed-*.json' -print | head -1)"
test -s "$ORDERS_EVIDENCE"
test -s "$FIXED_EVIDENCE"

ORDERS_OUT="$(java -cp "$CP" dev.insightj.cli.InsightJCli --input "$ORDERS_EVIDENCE")"
FIXED_OUT="$(java -cp "$CP" dev.insightj.cli.InsightJCli --input "$FIXED_EVIDENCE")"
ORDERS_JSON="$(java -cp "$CP" dev.insightj.cli.InsightJCli --input "$ORDERS_EVIDENCE" --json)"

grep -q "InsightJ analysis for GET /orders" <<<"$ORDERS_OUT"
grep -q "Findings: " <<<"$ORDERS_OUT"
grep -q "REPEATED_SELECT_N_PLUS_ONE" <<<"$ORDERS_OUT"
grep -q "OrderMapper.toDto" <<<"$ORDERS_OUT"
grep -q '"type" : "REPEATED_SELECT_N_PLUS_ONE"' <<<"$ORDERS_JSON"
grep -q "InsightJ analysis for GET /orders-fixed" <<<"$FIXED_OUT"
grep -q "Findings: 0" <<<"$FIXED_OUT"

if mvn -q dependency:tree | grep -qi "sentry" || grep -Rqi --exclude-dir=target --exclude=validate-local-mvp.sh "io\.sentry" pom.xml insightj-* demo scripts tests 2>/dev/null; then
  echo "Unexpected Sentry dependency/reference found" >&2
  exit 1
fi

echo "InsightJ live local MVP smoke validation passed."
echo "orders evidence: $ORDERS_EVIDENCE"
echo "orders-fixed evidence: $FIXED_EVIDENCE"
