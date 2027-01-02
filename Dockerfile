FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
# Tests run in development. They need Docker, which isn't available inside a build.
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN adduser -S -u 10001 mlconf
COPY --from=build /src/target/mlconf-back-*.jar /app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "/app.jar"]
