# ==============================================================================
# Stage 1: Build (JDK 27 + Maven Wrapper)
# Baixa dependencias em camada separada para aproveitar o cache do Docker.
# ==============================================================================
FROM eclipse-temurin:27-jdk AS builder

WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# Garante quebra de linha LF mesmo quando o build roda a partir de um checkout Windows
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src/ src/
RUN ./mvnw package -DskipTests -B

# ==============================================================================
# Stage 2: Runtime leve e seguro (apenas JRE 27 + usuario nao-root)
# ==============================================================================
FROM eclipse-temurin:27-jre

WORKDIR /app

# Instala curl minimo para HEALTHCHECK e cria usuario nao-root (boas praticas CIS Docker)
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system appgroup \
    && useradd --system --gid appgroup appuser

COPY --from=builder --chown=appuser:appgroup /workspace/target/projetoadvogado-backend-*.jar /app/app.jar

USER appuser

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=prod
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD curl -fsS http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
