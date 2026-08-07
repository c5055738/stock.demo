FROM node:22-alpine AS frontend-build

WORKDIR /frontend

COPY src/main/resources/static/package.json src/main/resources/static/package-lock.json ./
RUN npm ci

COPY src/main/resources/static/ ./
RUN npm run build

FROM eclipse-temurin:21-jdk-jammy AS build

WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -DskipTests dependency:go-offline

COPY src src
COPY --from=frontend-build /frontend/dist/ src/main/resources/static/
RUN ./mvnw -q -DskipTests clean package

FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

COPY --from=build /workspace/target/demo-0.0.1-SNAPSHOT.jar app.jar

ENV SERVER_ADDRESS=0.0.0.0
ENV SERVER_PORT=10000
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70.0"

EXPOSE 10000

ENTRYPOINT ["java", "-jar", "app.jar"]
