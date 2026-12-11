#!/usr/bin/env bash
# Uso: ./infra/up.sh [mq|kafka|apps|oracle|all]   (all = todo en una sola máquina, para desarrollo)
set -euo pipefail
cd "$(dirname "$0")"
docker network inspect pedidos360-net >/dev/null 2>&1 || docker network create pedidos360-net
up() { docker compose -f "$1" up -d --build; }
case "${1:-all}" in
  mq) up mq/compose.yml ;;
  kafka) up kafka/compose.yml; up kafka/kafka-ui.yml ;;
  oracle) up oracle/compose.yml ;;
  apps) up apps/compose.yml ;;
  all) up mq/compose.yml; up kafka/compose.yml; up kafka/kafka-ui.yml; up oracle/compose.yml; up apps/compose.yml ;;
  *) echo "Opción inválida"; exit 1 ;;
esac
