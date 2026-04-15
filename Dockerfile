# Stage 1: Build
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Cache dependencies layer separately
COPY pom.xml .
RUN mvn dependency:go-offline -q

COPY src ./src
RUN mvn package -DskipTests -q

# Download Playwright's Chromium into the build image (used as fallback scraper)
RUN mvn -q exec:java -Dexec.mainClass="com.microsoft.playwright.CLI" \
    -Dexec.args="install chromium" || true

# Stage 2: Runtime
# Using jammy (Ubuntu 22.04) — required by Playwright's bundled Chromium (needs glibc)
FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /app

# System libraries required by Chromium (Playwright fallback)
RUN apt-get update && apt-get install -y --no-install-recommends \
    libnss3 libnspr4 libatk1.0-0 libatk-bridge2.0-0 libcups2 \
    libdrm2 libxcb1 libxkbcommon0 libatspi2.0-0 libx11-6 \
    libxcomposite1 libxdamage1 libxext6 libxfixes3 libxrandr2 \
    libgbm1 libpango-1.0-0 libcairo2 libasound2 \
    && rm -rf /var/lib/apt/lists/*

# Copy Playwright browser binaries from build stage
COPY --from=build /root/.cache/ms-playwright /root/.cache/ms-playwright

# Non-root user
RUN addgroup --system appgroup && adduser --system --ingroup appgroup appuser
USER appuser

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
