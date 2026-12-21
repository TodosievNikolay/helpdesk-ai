# ---- 1. build the jar ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
# pom first: the dependency layer is cached until the pom changes
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q package -DskipTests \
    && java -Djarmode=tools -jar target/helpdesk-ai-*.jar extract --layers --launcher --destination /extracted

# ---- 2. small runtime image, non-root ----
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
USER app
WORKDIR /app
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./
EXPOSE 8083
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "org.springframework.boot.loader.launch.JarLauncher"]
