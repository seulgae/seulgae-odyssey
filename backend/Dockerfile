FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /build
COPY gradlew build.gradle settings.gradle ./
COPY gradle ./gradle
COPY src ./src
RUN sh ./gradlew --no-daemon bootJar && cp build/libs/odyssey-*.jar /app.jar

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app.jar ./app.jar
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
