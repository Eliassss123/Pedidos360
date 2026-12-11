# Qué pide la Evaluación Final Transversal que el proyecto anterior no tenía

El proyecto original (Cloud-tienda-duoc) era una tienda con pedidos de productos, pagos e inventario. Ya traía Kafka, RabbitMQ declarativo, workers y varios servicios. El transversal cambia el dominio (Pedidos360: pedidos de comida con estados, cocina, boleta, auditoría y reportes) y endurece los requisitos técnicos. Esta tabla muestra qué es nuevo y qué se reutilizó.

## Cosas nuevas (no existían o eran distintas)

| Tema | Proyecto anterior | Transversal / Pedidos360 |
| --- | --- | --- |
| IDaaS | Keycloak / Cognito | Azure AD (Entra ID): login con MSAL en el frontend (redirect a `/auth/callback`) y roles como App Roles |
| Roles | admin / usuario | Admin, Operador, Cliente, Auditor, con reglas distintas por endpoint y por vista |
| Validación JWT | Resource server contra Keycloak | Resource server contra el issuer de Azure AD v2 + validación de audiencia + conversión del claim `roles` |
| API Manager | No existía | AWS API Gateway (HTTP API) con authorizer JWT de Azure AD delante de los microservicios (`infra/aws/create-http-api.sh`) |
| Base de datos | PostgreSQL / Aurora | Base cloud Oracle (RDS); un esquema por microservicio. Oracle local con compose para desarrollo |
| Dominio | Productos, pago, stock | Máquina de estados del pedido: CREADO → ACEPTADO → EN_PREPARACION → DESPACHADO → ENTREGADO, y CANCELADO |
| RabbitMQ | Solo topología declarada (exchanges/colas), sin código que publique ni consuma | Productores y consumidores reales en el código (email, cocina, boleta) con ACK manual |
| DLQ | Declarada pero sin lógica | Mensajes rechazados van a la DLQ y un listener los registra en logs (con `x-death`) y en una métrica |
| Microservicio admin de RabbitMQ | No existía | `ms-pedidos360-rabbit-admin`: crear/eliminar colas y exchanges, crear/eliminar bindings, listar |
| Kafka | 2 topics (orders.created / results) y workers | Topics `orders.events` y `audit.timeline` con productores y consumidores en servicios distintos (report y audit) y DLT por consumidor |
| Microservicio admin de Kafka | Existía, con seguridad propia | Mantiene la función y pasa a usar la seguridad común (solo Admin) |
| Servicios nuevos | — | Notificaciones (consumidor RabbitMQ), Auditoría (consumidor Kafka, solo lectura) y Reportes (KPIs desde Kafka) |
| Frontend | Angular con Keycloak | Angular 20 con MSAL, guards por rol, vistas por rol (dashboard, pedidos, catálogo, reportes, auditoría) |
| Despliegue | Stacks CloudFormation / Lambda / SQS | Tres VM (apps, MQ, Kafka) con docker compose y el API Gateway al frente |
| Entrega | — | Repositorio GitHub con buen versionamiento, más defensa en video individual (80%) |

## Lo que se reutilizó

La estructura Maven multi-módulo, el clúster de 3 ZooKeeper + 3 brokers con Kafka UI, el clúster RabbitMQ de 2 nodos, el servicio de administración de Kafka y el estilo de configuración por variables de entorno.

## Lo que se quitó

Workers de pago e inventario, Lambda, SQS, Keycloak/Cognito, los stacks CloudFormation y la base PostgreSQL.

## Decisiones que conviene saber para la defensa

- El caso no pide un BFF; se omitió y el API Gateway enruta directo a cada servicio.
- Los ejemplos de routing key del caso (`email.send.high`, `invoice.gen.pdf`) no calzan con los patrones `email.*` e `invoice.*` si se publican por el exchange topic. Por eso email e invoice se publican por `cmd.direct` y cocina por `cmd.topic` (`kitchen.ticket.thermal`, que sí calza con `kitchen.#`).
- El stock se reserva al pasar a ACEPTADO y se libera si se cancela un pedido ya aceptado.
