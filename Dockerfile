# syntax=docker/dockerfile:1
# Uso: docker build --build-arg MODULE=ms-pedidos360-orders -t pedidos360/orders .
FROM maven:3.9-eclipse-temurin-21 AS build
ARG MODULE
WORKDIR /src
COPY pom.xml .
COPY common common
COPY ms-pedidos360-orders ms-pedidos360-orders
COPY ms-pedidos360-catalog ms-pedidos360-catalog
COPY ms-pedidos360-notify ms-pedidos360-notify
COPY ms-pedidos360-audit ms-pedidos360-audit
COPY ms-pedidos360-report ms-pedidos360-report
COPY ms-pedidos360-rabbit-admin ms-pedidos360-rabbit-admin
COPY ms-pedidos360-kafka-admin ms-pedidos360-kafka-admin
# Caché de ~/.m2 compartido entre builds: las 7 imágenes no descargan las dependencias 7 veces
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -pl ${MODULE} -am package -DskipTests

FROM eclipse-temurin:21-jre
ARG MODULE
WORKDIR /app
COPY --from=build /src/${MODULE}/target/*.jar app.jar
RUN useradd -r -u 1001 app && chown app /app
USER app
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
