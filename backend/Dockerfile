## Build stage
FROM eclipse-temurin:22-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN ./gradlew --version
COPY src ./src
RUN ./gradlew clean bootJar -x test --no-daemon

## Runtime stage
FROM eclipse-temurin:22-jre
WORKDIR /app
RUN useradd --create-home --shell /bin/bash appuser
COPY --from=build /workspace/build/libs/*.jar app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
