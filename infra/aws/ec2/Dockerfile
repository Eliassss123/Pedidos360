# Imagen minima para la EC2: los .jar ya vienen compilados (una sola compilacion Maven para las 7 apps)
FROM eclipse-temurin:21-jre
ARG MODULE
COPY ${MODULE}/target/*.jar /app/app.jar
RUN useradd -r -u 1001 app
USER app
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
