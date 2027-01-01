# Local verification — 2026-11-18

Completed against the existing `ite-postgres`, MongoDB and three Kafka brokers.
No Java or application configuration files were changed.

- Initial source snapshot: the pre-existing `public.cdc_probe` row appeared in MongoDB.
- Streaming: probe UPDATE, DELETE and INSERT all appeared in MongoDB.
- Actual order schema: temporary orders, addresses and items replicated successfully.
- UUID keys, composite item keys and exact decimal strings were verified.
- Temporary order/address/item rows were deleted and their MongoDB removal verified.
- The documented `bash deployment/cdc/start.sh` command passed on a repeated run.
- Worker recovery: a probe update committed while Connect was stopped arrived
  after restart; the baseline probe row was then restored.
- All five connectors and all five tasks reported RUNNING after restart.
- `order_cdc_slot` was active; retained WAL was 392 bytes at the final check.
- Compose validation, Python compilation and shell syntax checks passed.

Live endpoints: Connect http://localhost:18083; Kafka UI http://localhost:18080.
PostgreSQL source: `db_order`; MongoDB destination: `istad_order_cdc`.

Source order/address/item tables were empty before testing and left empty afterward.
The `cdc_probe` table and its baseline row remain for repeatable exercises.
No application API-to-PostgreSQL write behavior is claimed: the existing Order API
continues writing directly to its original MongoDB database.
