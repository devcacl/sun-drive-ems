# syntax=docker/dockerfile:1

# ---- Build stage: compile and package the jar with the Maven Wrapper ----
FROM eclipse-temurin:17-jdk AS build
WORKDIR /workspace

# Copy the build definition first so the dependency download is cached
# and only repeated when pom.xml changes.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q package -DskipTests

# ---- Runtime stage: only the JRE and the jar ----
FROM eclipse-temurin:17-jre
WORKDIR /app

# Run as an unprivileged user instead of root.
RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /workspace/target/*.jar app.jar
USER app

# JVM flags sized for small containers (e.g. Render free, 512 MB). They live in
# JAVA_TOOL_OPTIONS instead of the ENTRYPOINT so the platform can override them
# without rebuilding: flags on the java command line would win over the variable.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"

# The platform can override the port with the PORT variable.
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
