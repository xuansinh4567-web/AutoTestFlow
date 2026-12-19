# ---------- Build stage ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
# Tải dependency trước để cache layer: chỉ tải lại khi pom.xml đổi
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# ---------- Runtime stage ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system app && useradd --system --gid app app \
    && mkdir -p /app/data/screenshots && chown -R app:app /app
COPY --from=build /build/target/*.jar app.jar
USER app
EXPOSE 8080
ENV SCREENSHOT_DIR=/app/data/screenshots
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
