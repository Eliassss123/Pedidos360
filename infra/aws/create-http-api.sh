#!/usr/bin/env bash
# Crea un API Gateway HTTP API con authorizer JWT (Azure AD) y rutas hacia los microservicios en EC2.
# Requisitos: aws cli v2 autenticado. Variables obligatorias abajo.
set -euo pipefail

: "${TENANT_ID:?}" "${API_CLIENT_ID:?}" "${APPS_HOST:?IP/DNS público o privado (VPC link) de la VM apps}"
API_NAME="${API_NAME:-pedidos360-api}"
REGION="${AWS_REGION:-us-east-1}"
ISSUER="https://login.microsoftonline.com/${TENANT_ID}/v2.0"
# Token v2 de Azure AD: aud = GUID del API (se acepta también api://GUID)

API_ID=$(aws apigatewayv2 create-api --region "$REGION" --name "$API_NAME" --protocol-type HTTP \
  --cors-configuration "AllowOrigins=${FRONTEND_ORIGIN:-http://localhost:4200},AllowMethods=GET,POST,PUT,DELETE,OPTIONS,AllowHeaders=authorization,content-type" \
  --query ApiId --output text)

AUTH_ID=$(aws apigatewayv2 create-authorizer --region "$REGION" --api-id "$API_ID" --name azure-ad-jwt \
  --authorizer-type JWT --identity-source '$request.header.Authorization' \
  --jwt-configuration "{\"Issuer\":\"${ISSUER}\",\"Audience\":[\"${API_CLIENT_ID}\",\"api://${API_CLIENT_ID}\"]}" \
  --query AuthorizerId --output text)

# prefijo de ruta -> puerto del microservicio
declare -A ROUTES=(
  ["/api/orders"]=8081 ["/api/catalog"]=8083 ["/api/admin/kafka"]=8084
  ["/api/report"]=8085 ["/api/audit"]=8086 ["/api/admin/rabbit"]=8087
)

for prefix in "${!ROUTES[@]}"; do
  port="${ROUTES[$prefix]}"
  INTEGRATION_ID=$(aws apigatewayv2 create-integration --region "$REGION" --api-id "$API_ID" \
    --integration-type HTTP_PROXY --integration-method ANY --payload-format-version 1.0 \
    --integration-uri "http://${APPS_HOST}:${port}/" --query IntegrationId --output text)
  # Reenvía el path original completo (/api/orders/...) al microservicio
  aws apigatewayv2 update-integration --region "$REGION" --api-id "$API_ID" --integration-id "$INTEGRATION_ID" \
    --request-parameters "overwrite:path=\$request.path" >/dev/null
  for route in "ANY ${prefix}" "ANY ${prefix}/{proxy+}"; do
    aws apigatewayv2 create-route --region "$REGION" --api-id "$API_ID" --route-key "$route" \
      --target "integrations/${INTEGRATION_ID}" --authorization-type JWT --authorizer-id "$AUTH_ID" >/dev/null
  done
done

aws apigatewayv2 create-stage --region "$REGION" --api-id "$API_ID" --stage-name '$default' --auto-deploy >/dev/null
echo "API listo: https://${API_ID}.execute-api.${REGION}.amazonaws.com"
echo "Pon esa URL en frontend environment.prod.ts (apiBaseUrl)."
