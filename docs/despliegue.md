# Despliegue

Desarrollo local (una sola máquina con Docker):

```
./infra/up.sh all
cd frontend-pedidos360 && npm install && npm start
```

Antes configura `infra/apps/.env` (copia `.env.example`).

## AWS Academy Learner Lab (lo que está desplegado)

Opción de menor costo: todo en el stack de CloudFormation `pedidos360` (`infra/aws/pedidos360.yml`):

- Una EC2 `t3.large` con todos los contenedores, incluido Oracle Free (RDS for Oracle seguiría cobrando con el lab apagado).
- API Gateway HTTP API: sirve el frontend por HTTPS y valida el JWT de `/api/*`.
- Cognito: login, con un grupo por rol. Para usar Azure AD, cambia `authProvider` a `'azure'` en los `environment*.ts`, y el emisor y la audiencia en el stack y en `infra/aws/deploy.sh`.
- TLS en todo el trayecto por internet: navegador → API Gateway y API Gateway → EC2 (mínimo TLS 1.2). En la EC2, Caddy obtiene y renueva el certificado de Let's Encrypt para `<ip-con-guiones>.sslip.io`.
- La EC2 abre 443 (y 80 para renovar el certificado), y Caddy rechaza lo que no traiga el encabezado secreto del API Gateway. El lab no permite Cloud Map, que daría una conexión privada.

Crear el stack: `aws cloudformation deploy --stack-name pedidos360 --template-file infra/aws/pedidos360.yml --parameter-overrides VpcId=... InstanceSubnetId=... ImageId=<Amazon Linux 2023> OriginSecret=<32+ caracteres>`. En una cuenta nueva, copia los valores `CognitoDomain` y `ClientId` del stack en los `environment*.ts`.

Desplegar cambios: `ORIGIN_SECRET=<el mismo> ./infra/aws/deploy.sh`.

Borrar todo: `aws cloudformation delete-stack --stack-name pedidos360` y `aws s3 rb s3://pedidos360-deploy-<cuenta>`.

## Alternativa con Azure AD, varias VM y RDS (no probada)

Despliegue en AWS (tres VM EC2 en la misma VPC, más RDS Oracle y API Gateway):

1. VM **mq**: copia `infra/mq`, ejecuta `docker network create pedidos360-net` y `docker compose -f mq/compose.yml up -d`.
2. VM **kafka**: copia `infra/kafka`, define `KAFKA_ADVERTISED_HOST=<IP privada>` y levanta `compose.yml` y `kafka-ui.yml`. Abre 9092-9094 en el security group solo hacia la VM apps.
3. **Oracle**: crea la instancia RDS for Oracle y los cuatro usuarios de `infra/oracle/init/01-users.sql` (ajusta nombres de PDB/servicio). Pon `DB_URL` con el endpoint de RDS.
4. VM **apps**: `infra/apps/.env` con `KAFKA_BOOTSTRAP=<ip-kafka>:9092,...` y `RABBIT_ADDRESSES=<ip-mq>:5672,<ip-mq>:5673`, luego `docker compose -f apps/compose.yml up -d --build`.
5. **API Gateway**: `TENANT_ID=... API_CLIENT_ID=... APPS_HOST=<ip-apps> FRONTEND_ORIGIN=... ./infra/aws/create-http-api.sh`.
6. Pon la URL resultante en `frontend-pedidos360/src/environments/environment.prod.ts` y publica el build (`npm run build`).

Los puertos 8081-8087 de la VM apps solo deben ser alcanzables desde el API Gateway; no los abras a internet.
