# Test Kafka topics and partitions

Run these commands from the repository root. Keep Kafka running. These exercises
use a separate topic, so they do not change the order topic or its saved offsets.

## What you will learn

| Test | What it demonstrates |
| --- | --- |
| Create and describe a topic | A topic contains independent partitions |
| Publish keyed messages | The same key routes to the same partition |
| Read metadata | Offsets belong to partitions, not individual keys |
| Run two consumers in one group | Service instances share the work |
| Stop one consumer | Another instance takes over its partitions |
| Use a different group | Another service can receive the same events |
| Inspect lag | See how far a group is behind |

## 0. Check Kafka setup

```bash
docker ps --format 'table {{.Names}}\t{{.Image}}\t{{.Ports}}'
```

Your existing `optimistic_williams` container publishes port 9092. Reuse it.
Do not start another container on that port. The container called `kafka` with
only `9092/tcp` has no published host port and is a separate broker.

If your existing container is stopped, start it:

```bash
docker start optimistic_williams
```

Only on a machine without an existing broker, with port 9092 available, create one:

```bash
docker run -d --name istad-kafka -p 9092:9092 apache/kafka:4.4.0
```

For that new container use `istad-kafka` in the variable below. This is a local
single-broker exercise; no persistent volume or production security is configured.

## 1. Select your broker container

```bash
export KAFKA_CONTAINER=optimistic_williams
```

If your container has another name, replace the value above.

## 2. Create and inspect a topic

```bash
docker exec "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server localhost:9092 --create --if-not-exists \
  --topic partition.lab.v1 --partitions 3 --replication-factor 1

docker exec "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server localhost:9092 --describe --topic partition.lab.v1
```

Expect three partitions: 0, 1, and 2. A partition is an ordered log inside a topic.
Offsets identify positions within each partition; different partitions can have
the same offset. Replication factor 1 means each partition has one copy.

## 3. Send messages with keys

```bash
docker exec -it "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server localhost:9092 --topic partition.lab.v1 \
  --reader-property parse.key=true --reader-property 'key.separator=|'
```

Paste one line at a time, then press Ctrl+C when finished:

```text
`order-001|{"orderId":"order-001","step":1}
order-002|{"orderId":"order-002","step":1}
order-001|{"orderId":"order-001","step":2}
order-003|{"orderId":"order-003","step":1}
order-001|{"orderId":"order-001","step":3}`
```

## 4. Read the topic with partition metadata

```bash
docker exec -it "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic partition.lab.v1 --from-beginning \
  --formatter-property print.partition=true --formatter-property print.offset=true \
  --formatter-property print.key=true --formatter-property print.value=true
```

Check that all `order-001` records have the same partition and increasing offsets,
and their steps appear as 1, 2, 3. Different keys can share a partition. Ordering is
within each partition, so there is no guaranteed total order across the topic.
This key routing assumes the default partitioner and an unchanged partition count.
Press Ctrl+C to stop reading.

To inspect only partition 0:

```bash
docker exec -it "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic partition.lab.v1 \
  --partition 0 --offset earliest \
  --formatter-property print.partition=true --formatter-property print.offset=true --formatter-property print.key=true
```

An empty partition will wait for messages. Choose another partition if needed.

## 5. Test how a consumer group shares partitions

Open two terminals. Set KAFKA_CONTAINER in each, then run this command in both:

```bash
export KAFKA_CONTAINER=optimistic_williams
docker exec -it "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic partition.lab.v1 \
  --group partition-lab-workers --from-beginning \
  --formatter-property print.partition=true --formatter-property print.offset=true --formatter-property print.key=true
```

Keep both consumer commands running. A consumer terminal waiting without output
is normal: it may own an empty partition, or previous messages may already be
committed. Do not press Ctrl+C yet.

In a third terminal, set the variable (exports are local to each terminal) and
inspect membership:

```bash
export KAFKA_CONTAINER=optimistic_williams
```

Then run:

```bash
docker exec "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 --describe \
  --group partition-lab-workers --members --verbose
```

Expect two membership rows: one with two partitions and the other with one.
If there is only one row, the second consumer is not running in this group.
For example, either consumer could own partitions 0 and 1 while the other owns 2;
the exact assignment can change.

In a fourth terminal run the producer from step 3 again and send:

```text
order-001|{"orderId":"order-001","step":4}
order-003|{"orderId":"order-003","step":2}
```

Based on your earlier output, `order-001` routes to partition 2 and `order-003`
to partition 1. Watch the two consumer consoles: each event should appear in the
console that owns its partition. This demonstrates sharing work between service
instances. These console consumers only print events; they do not call payment APIs.
 After the
group settles, send more keyed messages using step 3. Each partition is assigned
to one consumer in the group at a time. Stop one consumer and inspect membership
again: the remaining consumer takes over its partitions after a rebalance.
With four consumers and three partitions, one consumer has no assigned partition.

To test independent delivery, start another consumer using a different group,
such as `partition-lab-audit`. Keep the workers running and open another terminal:

```bash
export KAFKA_CONTAINER=optimistic_williams
docker exec -it "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic partition.lab.v1 \
  --group partition-lab-audit --from-beginning \
  --formatter-property print.partition=true \
  --formatter-property print.offset=true --formatter-property print.key=true
```

Send one more event. Both the audit group and one worker should receive it.
Think of workers as payment-service instances and audit as a separate service.
That group has its own offsets and can read the
same events independently. `--from-beginning` only applies when a group has no
valid saved offset; it does not rewind an existing group's committed offsets.

## 6. Inspect consumer lag

```bash
docker exec "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 --describe --group partition-lab-workers
```

Compare CURRENT-OFFSET, LOG-END-OFFSET, and LAG per partition. Console consumers
commit periodically, so wait briefly before checking again.

## 7. See metadata in the Spring application

Restart KafkaServiceApplication. OrderEventConsumer now prints topic, partition,
offset, key, and value. To test it, repeat step 3 using `order.created.v1` instead
of `partition.lab.v1`. The Spring listener subscribes to the order topic only.

The Java OrderEventProducer already uses the order ID as its message key.

## Troubleshooting and finish

- `port is already allocated`: reuse the broker publishing 9092; check `docker ps`.
- `container name already in use`: check `docker ps -a` before creating another.
- `No such container` or an empty container argument: export KAFKA_CONTAINER in that terminal.
- Only one consumer membership row: keep both consumer commands running with the same group ID.
- No events on restart: committed events do not automatically replay. Send a new event,
  or choose a new group ID with `--from-beginning` to read retained history.
- No Spring logs for the lab topic: the Spring listener subscribes to `order.created.v1`.
- Topic naming warning: avoid creating another topic whose name only swaps dots for underscores.

Press Ctrl+C in each producer and consumer terminal when finished. Keep the broker
running for your Spring application. These exercises do not delete topics or reset offsets.

Reference: [Apache Kafka operations](https://kafka.apache.org/44/operations/basic-kafka-operations/).
