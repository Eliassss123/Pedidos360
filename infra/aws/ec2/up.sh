#!/usr/bin/env bash
# Se ejecuta dentro de la EC2 (lo lanza infra/aws/deploy.sh por SSM)
set -euo pipefail
cd /opt/pedidos360/src
docker run --rm -v "$PWD":/src -v m2:/root/.m2 -w /src maven:3.9-eclipse-temurin-21 mvn -B -q package -DskipTests
cd infra
# Nombre publico para el certificado TLS: la IP fija via sslip.io (no hay dominio propio)
TOKEN=$(curl -fsS -X PUT http://169.254.169.254/latest/api/token -H 'X-aws-ec2-metadata-token-ttl-seconds: 60')
IP=$(curl -fsS -H "X-aws-ec2-metadata-token: $TOKEN" http://169.254.169.254/latest/meta-data/public-ipv4)
echo "SITE_HOST=${IP//./-}.sslip.io" >> apps/.env
dc() { docker compose --env-file apps/.env "$@"; }
dc -f mq/compose.yml -f aws/ec2/mq.yml up -d
dc -f kafka/compose.yml -f aws/ec2/kafka.yml up -d
dc -f oracle/compose.yml -f aws/ec2/oracle.yml up -d --wait --wait-timeout 600
dc -f apps/compose.yml -f aws/ec2/apps.yml up -d --build
# Caddy monta carpetas que cambian en cada despliegue
docker restart p360-web
docker image prune -f >/dev/null
