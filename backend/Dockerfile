# ─── Stage 1: Build ─────────────────────────────────────────────────────
# Full JDK needed here (compiling requires javac), discarded after build.
FROM eclipse-temurin:21-jdk-jammy AS build

WORKDIR /app

# Copy wrapper + build files first — enables Docker layer caching.
# Dependencies only re-download when build.gradle actually changes,
# not on every source code edit.
COPY gradlew .
COPY gradle gradle
COPY build.gradle settings.gradle ./
RUN chmod +x gradlew

# Download dependencies as their own cached layer
RUN ./gradlew dependencies --no-daemon || true

# Now copy source and build
COPY src src
RUN ./gradlew bootJar --no-daemon -x test

# ─── Stage 2: Runtime ───────────────────────────────────────────────────
# JRE only — no compiler, no build tools, smaller attack surface and
# smaller image than carrying the full JDK into production.
FROM eclipse-temurin:21-jre-jammy

# Non-root user — running as root in a container is unnecessary risk.
RUN groupadd -r saferide && useradd -r -g saferide saferide

WORKDIR /app

# Uploads directory — see note above about this being a single-host
# stopgap, not a real multi-instance solution.
RUN mkdir -p /app/uploads && chown -R saferide:saferide /app

COPY --from=build /app/build/libs/*.jar app.jar
RUN chown saferide:saferide app.jar

USER saferide

EXPOSE 8080

# Actuator health endpoint is already exposed in application-prod.yml
# (management.endpoints.web.exposure.include: health). --start-period
# gives Flyway migrations + Spring context startup room before the
# healthcheck starts actually judging it — Week 8 logs tonight showed
# ~20-25s cold starts even locally, more headroom in constrained
# container resource limits.
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

VOLUME /app/uploads

# SPRING_PROFILES_ACTIVE is NOT set here on purpose — this stays generic.
# It's set at `docker run` / docker-compose / orchestrator level per
# environment (staging vs prod), so the same image works for both
# rather than baking one environment into the build.
ENTRYPOINT ["java", "-jar", "app.jar"]
