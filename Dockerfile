FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# The Kafka EC2 has 2 GB of RAM shared with Kafka: keep the build JVM small.
ENV MAVEN_OPTS="-Xmx384m"
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.jar"]
