# ---- build stage ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---- runtime stage: JRE only, non-root ----
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --uid 1001 riskguard
COPY --from=build /app/target/riskguard-*.jar app.jar
USER riskguard
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
