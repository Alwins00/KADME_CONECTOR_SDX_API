# -------- Stage 1: Build --------
FROM maven:3.9.9-eclipse-temurin-17 AS builder
WORKDIR /workspace

# Copia lo mínimo para cache de dependencias
COPY pom.xml ./
COPY .mvn/ .mvn/
COPY mvnw .
RUN chmod +x mvnw && ./mvnw -B -q -DskipTests dependency:go-offline

# Copia el código y compila (forzamos el boot jar)
COPY src/ src/
RUN ./mvnw -B -DskipTests clean package spring-boot:repackage

# Copia de forma robusta el jar (ignorando el .original)
RUN set -eux; \
    ls -lah target || true; \
    BOOT_JAR="$(ls -1 target/*.jar 2>/dev/null | grep -v '\.original$' | head -n1 || true)"; \
    if [ -z "$BOOT_JAR" ]; then \
      echo 'No se encontró boot JAR. Reintentando repackage...'; \
      ./mvnw -B -DskipTests spring-boot:repackage; \
      BOOT_JAR="$(ls -1 target/*.jar 2>/dev/null | grep -v '\.original$' | head -n1 || true)"; \
    fi; \
    test -n "$BOOT_JAR"; \
    cp "$BOOT_JAR" /workspace/app.jar

# -------- Stage 2: Runtime --------
FROM eclipse-temurin:17-jre-jammy

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError -Djava.security.egd=file:/dev/./urandom" \
    SPRING_PROFILES_ACTIVE=prod \
    SERVER_PORT=9008

# Usuario no-root
RUN useradd --system --uid 1001 spring && mkdir -p /app && chown -R spring:spring /app
USER spring
WORKDIR /app

COPY --from=builder /workspace/app.jar /app/app.jar

EXPOSE 9008
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]
