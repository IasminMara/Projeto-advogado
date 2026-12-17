# ==============================================================================
# Stage 1: Build (JDK 27 + Maven Wrapper)
# Baixa dependencias em camada separada para aproveitar o cache do Docker.
# ==============================================================================
FROM eclipse-temurin:27-jdk AS builder

WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src/ src/
RUN ./mvnw package -DskipTests -B

# ==============================================================================
# Stage 2: Runtime leve e seguro (apenas JRE 27 + usuario nao-root)
# ==============================================================================
FROM eclipse-temurin:27-jre

WORKDIR /app

# Boas praticas de seguranca (CIS Docker): nunca rodar aplicacao Java como root
RUN groupadd --system appgroup && useradd --system --gid appgroup appuser

COPY --from=builder --chown=appuser:appgroup /workspace/target/*.jar /app/app.jar

USER appuser

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=prod
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD curl -fsS http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
