#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT"

mvn -q -pl insightj-cli -am package

CP="insightj-cli/target/classes:insightj-core/target/classes"
for jar in insightj-cli/target/dependency/*.jar insightj-core/target/dependency/*.jar; do
  [[ -e "$jar" ]] && CP="$CP:$jar"
done
# Ensure runtime dependencies exist even if package did not copy them.
mvn -q -pl insightj-cli dependency:copy-dependencies >/dev/null
CP="insightj-cli/target/classes:insightj-core/target/classes:insightj-cli/target/dependency/*"

POSITIVE_OUT="$(java -cp "$CP" dev.insightj.cli.InsightJCli --input samples/validation/n-plus-one-orders.json)"
NEGATIVE_OUT="$(java -cp "$CP" dev.insightj.cli.InsightJCli --input samples/validation/not-n-plus-one-orders.json)"
JSON_OUT="$(java -cp "$CP" dev.insightj.cli.InsightJCli --input samples/validation/n-plus-one-orders.json --json)"

grep -q "Findings: 1" <<<"$POSITIVE_OUT"
grep -q "Repeated SELECTs: 21/22" <<<"$POSITIVE_OUT"
grep -q "OrderMapper.toDto(OrderMapper.java:14)" <<<"$POSITIVE_OUT"
grep -q "Findings: 0" <<<"$NEGATIVE_OUT"
grep -q '"type" : "REPEATED_SELECT_N_PLUS_ONE"' <<<"$JSON_OUT"
grep -q '"repeatedQueryCount" : 21' <<<"$JSON_OUT"

echo "InsightJ local MVP smoke validation passed."
