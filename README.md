# Pedidos360 — Evaluación Final Transversal DSY1107

Solución de microservicios (Spring Boot 3.4 / Java 21) con frontend Angular 20, login con Amazon Cognito o Azure AD (configurable), RabbitMQ en clúster, Kafka con 3 ZooKeeper y 3 brokers, base Oracle y API Gateway.

## Componentes

| Módulo | Puerto | Rol |
| --- | --- | --- |
| ms-pedidos360-orders | 8081 | Pedidos, máquina de estados, productor Kafka y RabbitMQ |
| ms-pedidos360-notify | 8082 | Consumidor RabbitMQ (email, cocina, boleta) + DLQ |
| ms-pedidos360-catalog | 8083 | Productos y stock |
| ms-pedidos360-kafka-admin | 8084 | Administración de tópicos Kafka (Admin) |
| ms-pedidos360-report | 8085 | KPIs y productos top desde Kafka (Admin) |
| ms-pedidos360-audit | 8086 | Línea de tiempo de auditoría desde Kafka (Admin/Auditor) |
| ms-pedidos360-rabbit-admin | 8087 | Administración de colas, exchanges y bindings (Admin) |
| common | — | Seguridad JWT (Cognito o Azure AD), topología RabbitMQ, eventos, utilidades |
| frontend-pedidos360 | 4200 | Angular + Cognito o MSAL |

Roles (App Roles de Azure AD): Admin, Operador, Cliente, Auditor.

## Cómo levantarlo

1. Configura Azure AD según `docs/azure-ad.md` y completa `infra/apps/.env` (desde `.env.example`) y los `environment*.ts` del frontend.
2. `./infra/up.sh all` levanta RabbitMQ, Kafka (+ UI en :8089), Oracle y los servicios.
3. `cd frontend-pedidos360 && npm install && npm start`.

Backend por separado: `mvn verify` (tests con H2, no requieren Oracle).

## Documentación

- `docs/nuevo-vs-proyecto-anterior.md`: qué agrega el transversal respecto del proyecto original.
- `docs/rubrica.md`: indicador de la rúbrica → dónde se cumple.
- `docs/azure-ad.md` y `docs/despliegue.md`: configuración de Azure y despliegue en AWS.

## Estado de verificación

Verificado localmente (Docker Desktop, Java 21, Node 24):

- `mvn verify`: 8 módulos y 80 tests en verde (incluye slices `@WebMvcTest` y `@DataJpaTest` con H2).
- `npm run build` y `npm run build:dev` sin errores.
- `docker compose build` de las 7 apps desde la raíz.
- RabbitMQ: clúster de 2 nodos formado, `definitions.json` importado, política HA con espejo en el nodo 2, rechazo → DLQ con log y métrica, y failover al apagar el nodo 1.
- Kafka: quórum de 3 ZooKeeper, 3 brokers, topics con RF 3, consumidores de report y audit, DLT de ambos, Kafka UI.
- Oracle Free local: usuarios de `01-users.sql` y DDL de Hibernate en 4 esquemas.
- Flujo de pedido completo, reserva y liberación de stock, auditoría, KPIs y servicios de administración, con 401/403 por rol (firmando JWT locales con los mismos claims que Azure AD).

En AWS (Learner Lab, ver `docs/despliegue.md`): EC2 + API Gateway + Cognito desplegados; login con los 4 roles, flujo de pedido, 401/403, auditoría y KPIs verificados.

Pendiente: login real con Azure AD y RDS for Oracle.
