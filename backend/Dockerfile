# --- Build stage ---
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Copy pom.xml first and pre-fetch dependencies so Docker can cache this layer
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Now copy the full source tree (src/main/java AND src/main/resources,
# which is where application.yml lives — a partial copy here is the #1 cause
# of "Could not resolve placeholder" errors at runtime).
COPY src ./src
RUN mvn -B clean package -DskipTests

# --- Run stage ---
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

# Copy only the final executable fat jar (not *.jar.original, which Maven
# also leaves behind and which a bare "*.jar" glob could ambiguously match)
COPY --from=build /app/target/crud-backend.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
