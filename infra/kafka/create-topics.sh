#!/usr/bin/env bash
# Crea los topics del caso Pedidos360 (opcional: kafka-admin también los declara al arrancar).
set -euo pipefail
broker="${KAFKA_CONTAINER:-kafka1}"

create_topic() {
  docker exec "$broker" kafka-topics --bootstrap-server kafka1:29092 \
    --create --if-not-exists --topic "$1" --partitions 3 --replication-factor 3 "${@:2}"
}

create_topic orders.events --config cleanup.policy=delete --config retention.ms=604800000 --config min.insync.replicas=2
create_topic audit.timeline --config cleanup.policy=compact,delete --config retention.ms=2592000000 --config min.insync.replicas=2
create_topic orders.events.report.DLT --config cleanup.policy=delete --config retention.ms=1209600000
create_topic audit.timeline.audit.DLT --config cleanup.policy=delete --config retention.ms=1209600000
