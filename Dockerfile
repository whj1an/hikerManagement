FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY gradlew build.gradle.kts settings.gradle.kts ./
COPY gradle gradle
COPY src src
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew && ./gradlew --no-daemon bootJar

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/build/libs/*.jar /app/carhms.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/carhms.jar"]
