# Build the executable JAR with mvnw clean verify before building this image.
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --chown=10001:10001 target/sportmate-backend-0.0.1-SNAPSHOT.jar /app/sportmate.jar
USER 10001:10001
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65.0 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/sportmate.jar"]
