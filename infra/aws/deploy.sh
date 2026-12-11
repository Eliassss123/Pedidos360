#!/usr/bin/env bash
# Compila el frontend, empaqueta el codigo y lo despliega en la EC2 por SSM (sin SSH).
# Requisitos: aws cli v2 con credenciales, node, y el stack "pedidos360" creado (ver docs/despliegue.md).
set -euo pipefail
: "${ORIGIN_SECRET:?el mismo valor usado al crear el stack}"
export AWS_DEFAULT_REGION="${AWS_REGION:-us-east-1}" AWS_PAGER="" MSYS_NO_PATHCONV=1
cd "$(dirname "$0")/../.."
out() { aws cloudformation describe-stacks --stack-name pedidos360 --query "Stacks[0].Outputs[?OutputKey=='$1'].OutputValue" --output text | tr -d '\r'; }
URL=$(out Url); POOL=$(out UserPoolId); CLIENT=$(out ClientId); INSTANCE=$(out InstanceId)
ACCOUNT=$(aws sts get-caller-identity --query Account --output text | tr -d '\r')
BUCKET="pedidos360-deploy-${ACCOUNT}"

(cd frontend-pedidos360 && npm run build)

tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
tar -cf "$tmp/src.tar" --exclude=node_modules --exclude=target --exclude=.angular --exclude=.env .
mkdir -p "$tmp/infra/apps"
cat > "$tmp/infra/apps/.env" <<ENV
OIDC_ISSUER_URI=https://cognito-idp.${AWS_DEFAULT_REGION}.amazonaws.com/${POOL}
OIDC_AUDIENCES=${CLIENT}
FRONTEND_ORIGIN=${URL}
KAFKA_BOOTSTRAP=kafka1:29092,kafka2:29092,kafka3:29092
RABBIT_ADDRESSES=rabbitmq1:5672,rabbitmq2:5672
ORIGIN_SECRET=${ORIGIN_SECRET}
ENV
tar -rf "$tmp/src.tar" -C "$tmp" infra/apps/.env
gzip "$tmp/src.tar"

aws s3api head-bucket --bucket "$BUCKET" 2>/dev/null || aws s3 mb "s3://$BUCKET"
(cd "$tmp" && aws s3 cp src.tar.gz "s3://$BUCKET/src.tar.gz" --only-show-errors)
LINK=$(aws s3 presign "s3://$BUCKET/src.tar.gz" --expires-in 900 | tr -d '\r')
cat > "$tmp/ssm.json" <<JSON
{"executionTimeout":["3000"],"commands":["set -e","while [ ! -f /opt/pedidos360/.bootstrap-ok ]; do sleep 5; done","rm -rf /opt/pedidos360/src && mkdir -p /opt/pedidos360/src && cd /opt/pedidos360","curl -fsS '${LINK}' | tar -xz -C src","bash src/infra/aws/ec2/up.sh > /opt/pedidos360/up.log 2>&1 || { tail -40 /opt/pedidos360/up.log; exit 1; }","docker ps --format '{{.Names}} {{.Status}}'"]}
JSON
CMD=$(cd "$tmp" && aws ssm send-command --instance-ids "$INSTANCE" --document-name AWS-RunShellScript --parameters file://ssm.json --query Command.CommandId --output text | tr -d '\r')
echo "Desplegando ($CMD)..."
while :; do
  sleep 15
  st=$(aws ssm get-command-invocation --command-id "$CMD" --instance-id "$INSTANCE" --query Status --output text | tr -d '\r')
  case "$st" in Pending|InProgress|Delayed) ;; *) break ;; esac
done
aws s3 rm "s3://$BUCKET/src.tar.gz" --only-show-errors
aws ssm get-command-invocation --command-id "$CMD" --instance-id "$INSTANCE" --query '[StandardOutputContent,StandardErrorContent]' --output text
echo "$st  ->  $URL"
[ "$st" = Success ]
