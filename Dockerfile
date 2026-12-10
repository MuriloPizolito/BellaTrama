FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

COPY pom.xml .
COPY mvnw .
COPY .mvn .mvn

RUN chmod +x mvnw
RUN ./mvnw dependency:go-offline

COPY src src

RUN ./mvnw -DskipTests package


FROM eclipse-temurin:25-jre
WORKDIR /app

RUN useradd -m appuser

COPY --from=build --chown=appuser:appuser /app/target/bellatrama-0.0.1-SNAPSHOT.jar app.jar

USER appuser

ENTRYPOINT ["java", "-jar", "app.jar"]
