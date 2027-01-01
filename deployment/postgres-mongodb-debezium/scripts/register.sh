#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
BASE_URL="${CONNECT_URL:-http://localhost:18084}"
echo "Kafka Connect endpoint: $BASE_URL"
echo "Available plugins:"
curl --fail --silent --show-error "$BASE_URL/connector-plugins" | python3 -m json.tool
for config in connectors/postgres-source.json connectors/mongodb-orders-sink.json connectors/mongodb-order_items-sink.json connectors/mongodb-order_addresses-sink.json; do
  echo "Registering $config"
  curl --fail-with-body -sS -X POST "$BASE_URL/connectors" -H 'Content-Type: application/json' --data-binary "@$config"
  echo
done
echo "Done. Check connector tasks at $BASE_URL/connectors"
