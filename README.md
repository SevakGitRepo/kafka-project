# Kafka log pipeline demo

```
                 POST /api/logs                 topic "logs" (3 partitions, key = service)
 curl ───────▶ log-producer :8081 ──────────▶ ┌──────────── Kafka :9092 ────────────┐
                                              │  p0  │  p1  │  p2                    │
                                              └──────┴──────┴────────────────────────┘
                                                 │                    │
                         group "log-storage" (3 consumers,    group "log-alerts" (1 consumer,
                         one per partition) → stores logs     owns all partitions) → alerts
                                                 └──── log-consumer :8082 ────┘
```

Each consumer group reads **every** message independently and keeps its own offsets.
Inside a group, the partitions are split between that group's consumers.

## Run

```bash
docker-compose up -d                        # Kafka + Kafka UI (http://localhost:8080)
mvn -DskipTests package
java -jar log-producer/target/log-producer-0.0.1-SNAPSHOT.jar
java -jar log-consumer/target/log-consumer-0.0.1-SNAPSHOT.jar
```

## Try it

```bash
# one log (response shows the partition/offset Kafka stored it at)
curl -XPOST localhost:8081/api/logs -H 'Content-Type: application/json' \
  -d '{"service":"order-service","level":"ERROR","message":"DB timeout"}'

# a burst of random logs
curl -XPOST "localhost:8081/api/logs/generate?count=50"

curl localhost:8082/api/logs                       # stored logs (?service=&level=&limit=)
curl localhost:8082/api/alerts                     # FATAL or ≥3 ERRORs/60s per service
curl localhost:8082/api/stats                      # how many logs each partition/consumer thread handled

# Kafka's own view: offsets and lag per group
docker exec kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --all-groups
```

## Experiments

- **Lag / replay:** stop the consumer, generate logs, check the lag, and start the consumer again. It picks up where it stopped.
- **Rebalance:** start a second consumer on another port (`--server.port=8083`). The partitions are split again between the instances.
- **New group = full replay:** change a `groupId`. With `auto-offset-reset: earliest`, the new group reads the topic from the beginning.
