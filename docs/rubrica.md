# Rúbrica DSY1107 → dónde está en el proyecto

| Indicador (peso) | Dónde se cumple |
| --- | --- |
| Backend completo (11%) | 7 módulos `ms-pedidos360-*` + `common`; tests unitarios y de slice en cada uno |
| Frontend completo (9%) | `frontend-pedidos360` (compila con `npm run build`) |
| Frontend ↔ IDaaS (6%) | `src/app/core/msal.config.ts`, `auth.service.ts`, `guards.ts`, interceptor MSAL |
| Backend ↔ IDaaS (6%) | `common/.../security/Pedidos360SecurityConfig` + `AzureAdJwtConverter`; `@PreAuthorize` por endpoint |
| Base cloud (6%) | Entidades JPA + repositorios en orders, catalog, audit y report; driver `ojdbc11`; URL por `DB_URL` |
| Clúster RabbitMQ con compose (8%) | `infra/mq/compose.yml` (2 nodos + definitions.json + política HA) |
| Productores/consumidores RabbitMQ (12%) | `OrderEventsDispatcher` (productor) y `CommandListeners` en notify (consumidor, ACK manual) |
| DLQ con logs (6%) | `q.cmd.*.dlq` + listeners que loguean `x-death` y cuentan en `pedidos360.dlq.messages` |
| Admin RabbitMQ (6%) | `ms-pedidos360-rabbit-admin` (`/api/admin/rabbit`) |
| Kafka 3 ZK + 3 brokers (15%) | `infra/kafka/compose.yml`; Kafka UI en `infra/kafka/kafka-ui.yml` |
| Productores/consumidores Kafka (10%) | Orders produce `orders.events` y `audit.timeline`; report y audit consumen con DLT |
| Admin Kafka (5%) | `ms-pedidos360-kafka-admin` (`/api/admin/kafka`) |
