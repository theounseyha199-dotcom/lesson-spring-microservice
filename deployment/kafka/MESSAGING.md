# Local order messages

Run these commands from the repository root before starting either Java service in the same shell. For IntelliJ, set the equivalent environment variables in both run configurations using absolute paths.

```bash
export SPRING_CONFIG_ADDITIONAL_LOCATION="file:$PWD/deployment/kafka/client.properties"
export KAFKA_CA_PATH="$PWD/deployment/kafka/kafka-certs/localhost.crt"
export KAFKA_USERNAME=chhaya
read -rsp "Kafka password: " KAFKA_PASSWORD
export KAFKA_PASSWORD
```

Use the SASL password for the selected user in the local broker configuration. The certificate must match the brokers' localhost certificate. Keep private keys and passwords out of version control.

With the order service running and TOKEN set to a valid access token, send a message.

```bash
curl -i -H "Authorization: Bearer $TOKEN" -H 'Content-Type: text/plain' \
  --data 'hello' http://localhost:9292/api/v1/messages
```

The endpoint returns 204 after Kafka acknowledges the write and 400 for blank input. The kafka-service listener logs messages from order-message-event and continues to handle order.created.v1.
