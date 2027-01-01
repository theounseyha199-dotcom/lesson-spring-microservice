# PostgreSQL to MongoDB CDC for this project

No Java changes are required. This pipeline reads committed PostgreSQL changes;
the existing Order API still writes directly to its original MongoDB database.
Creating an order through that API therefore does not trigger this pipeline.

```text
ite-postgres:5432 / db_order
  -> Debezium PostgreSQL source
  -> Kafka cdc_order.public.<table>
  -> MongoDB Kafka sink (one connector per table)
  -> mongodb:27017 / istad_order_cdc / <table>
```

| PostgreSQL source table | MongoDB collection |
| --- | --- |
| public.orders | istad_order_cdc.orders |
| public.order_items | istad_order_cdc.order_items |
| public.order_addresses | istad_order_cdc.order_addresses |
| public.cdc_probe | istad_order_cdc.cdc_probe (isolated exercise) |

Each table becomes a separate collection. These documents are not the nested
`OrderDocument` used by the application's existing `istad_order.orders` collection.
Primary keys become an embedded MongoDB `_id` document, for example
`_id: {id: "<uuid>"}` or `_id: {id: 1, order_id: "<uuid>"}` for composite keys.
Other column names are preserved. PostgreSQL decimals use strings to preserve precision;
this is a raw replication database, not an application-compatible read model.
Cross-table transactions become separate MongoDB operations and reads can observe
intermediate states. Do not write application changes directly into these collections.

## Start or resume

Prerequisites: Docker, Docker Compose, Python 3, curl, sha1sum, tar, the existing project
containers/volumes and Docker network `ite-net`. Run from the repository root:

```bash
bash deployment/cdc/start.sh
```

The script reuses existing containers/volumes, enables `wal_level=logical` (one
PostgreSQL restart on first setup), prepares dedicated accounts and publication,
downloads the pinned MongoDB plugin, starts Connect and registers connectors.
It tests snapshot and streaming with `public.cdc_probe`, then inserts temporary
order/address/item records to verify UUIDs, composite keys and decimals. It removes
those temporary records from PostgreSQL and checks their removal from MongoDB. Existing order records are not modified.

The worker reuses the cluster's Confluent Kafka image pinned by digest, with
Debezium `3.7.0.Final` and MongoDB connector `3.1.2` installed as plugins. Downloaded
plugins are ignored by Git; Maven Central SHA-1 values detect partial downloads.
Connect uses port **18083** on localhost to avoid the Payment service's port 8083.
It connects to Kafka on Docker ports 9090, not host ports 29092/29094/29096.

Dedicated credentials are randomly generated once under `.local/cdc/`, ignored
by Git. The host directory is mode 0700; the credentials JSON is mode 0600. A
properties file is directly bind-mounted read-only so the non-root Connect worker
can read it. Connector JSON files contain file-provider references, not passwords.
Do not delete local credentials while the worker is using them.

## Inspect

```bash
python3 deployment/cdc/cdc.py status
curl -fsS http://localhost:18083/connectors
curl -fsS http://localhost:18083/connectors/order-postgres-source/status
curl -fsS http://localhost:18083/connectors/order-mongodb-orders/status
```

Every connector and task should be `RUNNING`. Kafka UI, if started, is at
http://localhost:18080. Source topics start with `cdc_order.public.`.

In your database GUI, connect to PostgreSQL at localhost:9543/database `db_order`
using your existing administrator account. Connect to MongoDB at localhost:2026
using your existing administrator account; inspect database `istad_order_cdc`.
No secrets are included in this document.

## Try a change yourself

Run these statements **one at a time** in PostgreSQL `db_order` and inspect MongoDB
`istad_order_cdc.cdc_probe` after each statement:

```sql
SELECT * FROM public.cdc_probe;
-- The initial snapshot test row has id=1.

INSERT INTO public.cdc_probe (id, message) VALUES (2, 'Hello from PostgreSQL');

UPDATE public.cdc_probe SET message = 'Updated in PostgreSQL' WHERE id = 2;

DELETE FROM public.cdc_probe WHERE id = 2;
```

For MongoDB Compass/mongosh, filter documents with `{ "_id.id": 2 }`. Wait briefly
after each committed SQL statement; replication is asynchronous.

To rerun the automated smoke test:

```bash
python3 deployment/cdc/cdc.py verify
```

The first run checks the pre-existing snapshot row, then verifies update, delete
and insert events. Later runs check the retained baseline row and streaming again;
they do not force a fresh snapshot or rewind Kafka offsets.

## Restart, stop, and troubleshoot

```bash
# Restart only the worker; offsets remain in Kafka.
docker compose -f deployment/cdc/docker-compose.yaml restart

# Stop only CDC, keeping databases, Kafka and all volumes.
docker compose -f deployment/cdc/docker-compose.yaml stop

# Inspect worker logs locally (logs may contain sensitive information).
docker logs --tail 100 istad-cdc-connect
```

An inactive replication slot retains PostgreSQL WAL while PostgreSQL receives
writes. Keep outages short and inspect retained WAL with `cdc.py status`. Do not
drop the slot or delete Kafka topics/volumes just to restart; that can require
reconciliation or a new snapshot. If retiring the pipeline permanently, remove its
source connector and explicitly retire `order_cdc_slot` after deciding how to
handle outstanding changes. Stopping the worker does not remove the slot.

If a task fails, inspect its `/status` endpoint and worker logs. Check all three
brokers are healthy (the cluster requires two replicas in sync), PostgreSQL reports
logical WAL, the plugin JAR checksum is valid, and the secret file exists. Do not
share resolved connector configuration or secret files in logs/screenshots.

Initial snapshots only run when there is no existing source offset. Connector
registration is idempotent using `PUT /connectors/<name>/config`. JSON files in
`connectors/` are generated by `cdc.py register` and can also be submitted using:

```bash
curl -fsS -X PUT http://localhost:18083/connectors/order-postgres-source/config \
  -H 'Content-Type: application/json' \
  --data-binary @deployment/cdc/connectors/order-postgres-source.json
```

References:

- [Debezium PostgreSQL connector](https://debezium.io/documentation/reference/3.7/connectors/postgresql.html)
- [MongoDB Kafka connector installation](https://www.mongodb.com/docs/kafka-connector/current/introduction/install/)
- [MongoDB CDC handlers](https://www.mongodb.com/docs/kafka-connector/current/sink-connector/fundamentals/change-data-capture/)
