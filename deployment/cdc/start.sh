#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."

# Reuse the existing named containers and their volumes.
docker start ite-postgres mongodb istad-kafka-1 istad-kafka-2 istad-kafka-3
python3 deployment/cdc/cdc.py prepare

plugin_dir=deployment/cdc/plugins/mongodb
plugin_jar="$plugin_dir/mongo-kafka-connect-3.1.2-all.jar"
mkdir -p "$plugin_dir"
if ! echo "750e2ae6da3807c6a410145d5f56e801c192db2a  $plugin_jar" | sha1sum --check --status; then
  curl --fail --location --retry 3 --continue-at - \
    https://repo.maven.apache.org/maven2/org/mongodb/kafka/mongo-kafka-connect/3.1.2/mongo-kafka-connect-3.1.2-all.jar \
    --output "$plugin_jar"
fi
echo "750e2ae6da3807c6a410145d5f56e801c192db2a  $plugin_jar" | sha1sum --check
pg_archive=deployment/cdc/plugins/debezium-postgres-3.7.0.Final.tar.gz
if ! echo "88f6136e71c9108cee6f07779cf54c89b300429e  $pg_archive" | sha1sum --check --status; then
  curl --fail --location --retry 3 --continue-at - \
    https://repo.maven.apache.org/maven2/io/debezium/debezium-connector-postgres/3.7.0.Final/debezium-connector-postgres-3.7.0.Final-plugin.tar.gz \
    --output "$pg_archive"
fi
echo "88f6136e71c9108cee6f07779cf54c89b300429e  $pg_archive" | sha1sum --check
tar -xzf "$pg_archive" -C deployment/cdc/plugins
docker compose -f deployment/cdc/docker-compose.yaml up -d
python3 deployment/cdc/cdc.py register
python3 deployment/cdc/cdc.py verify
python3 deployment/cdc/cdc.py status
