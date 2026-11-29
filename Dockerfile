# One image: the built frontend (a static bundle) served by the Spring Boot backend.
FROM node:22-alpine AS web
WORKDIR /repo
COPY frontend/package.json frontend/package-lock.json frontend/
RUN npm --prefix frontend ci
COPY frontend frontend
COPY styles styles
RUN npm --prefix frontend run build

FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY backend/gradlew backend/settings.gradle.kts backend/build.gradle.kts ./
COPY backend/gradle gradle
COPY backend/config config
COPY backend/src src
RUN ./gradlew --no-daemon bootJar -x test

FROM eclipse-temurin:21-jre AS runtime
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && useradd --system --no-create-home app
WORKDIR /app
COPY --from=build /src/build/libs/app.jar /app/app.jar
COPY --from=web /repo/frontend/dist /app/static
ENV STATIC_DIR=/app/static PORT=8080 APP_ENV=production JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
USER app
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=5 \
  CMD curl -fsS "http://127.0.0.1:${PORT}/api/health" > /dev/null || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
