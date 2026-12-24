FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /build
COPY --chmod=0755 mvnw ./mvnw
COPY .mvn/ .mvn/
COPY pom.xml ./
COPY src/main/ src/main/
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S stages && adduser -S -G stages stages
WORKDIR /app
COPY --from=build /build/target/gestion-stages-0.0.1-SNAPSHOT.jar ./app.jar
USER stages
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
