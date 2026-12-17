# PostgreSQL → MongoDB with Debezium (Local Demo)

Pipeline: PostgreSQL (`db_order`) → Debezium PostgreSQL Connector → Kafka → Debezium MongoDB Sink Connectors → MongoDB (`istad_order_cdc`).

## Requirements
- Docker + Docker Compose
- curl (and Python3 for readable plugin output)

## Run

```bash
docker compose up -d
curl http://localhost:18084/connector-plugins
bash scripts/register.sh
for n in postgres-order-source mongodb-orders-sink mongodb-order-items-sink mongodb-order-addresses-sink; do
  curl -s "http://localhost:18084/connectors/$n/status"; echo
done
```

### Test PostgreSQL

```bash
docker compose exec postgres psql -U postgres -d db_order -c "INSERT INTO orders(id,customer_name,status) VALUES (102,'Sokha','PENDING');"
docker compose exec postgres psql -U postgres -d db_order -c "UPDATE orders SET status='COMPLETED' WHERE id=102;"
docker compose exec postgres psql -U postgres -d db_order -c "DELETE FROM orders WHERE id=102;"
```

### Inspect MongoDB

```bash
docker compose exec mongodb mongosh istad_order_cdc --eval 'db.orders.find().toArray()'
docker compose exec mongodb mongosh istad_order_cdc --eval 'db.order_items.find().toArray()'
docker compose exec mongodb mongosh istad_order_cdc --eval 'db.order_addresses.find().toArray()'
```

### Connect from desktop

- PostgreSQL: `localhost:15432`, database `db_order`, user `postgres`, password `postgres_demo`
- MongoDB: `mongodb://localhost:27018` (no authentication, local demo only)
- Kafka Connect REST API: `http://localhost:18084`
- Kafka runs only inside the Compose network and does not use your host `9092`.

### Notes

- `init.sql` runs only on first PostgreSQL database creation, not on later restarts.
- This is a *fresh local demo*, not an import of an existing `db_order`.
- Avoid production use without authentication, TLS, least-privilege database users, backup/restore, persistent Kafka storage, and operational monitoring.
- Do not use `docker compose down -v` unless you intend to delete the demo databases.
- The demo includes `orders`, `order_items`, and `order_addresses` with simplified columns. For your existing database schema, create the PostgreSQL publication there and adjust the connector hostname and credentials.
- If a plugin class is absent in `/connector-plugins`, install or use a Kafka Connect distribution that includes the correct Debezium plugins.
