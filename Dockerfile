# Build stage: compile and package the Spring Boot fat jar
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Copy the wrapper and pom first so dependency resolution is cached between builds
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q -DskipTests package

# Runtime stage: JRE only, non-root user
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /workspace/target/ticket-booking-engine-*.jar app.jar

USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
