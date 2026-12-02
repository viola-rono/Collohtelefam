FROM gradle:8.12.1-jdk21 AS build
WORKDIR /src

COPY backend/settings.gradle.kts ./settings.gradle.kts
COPY backend/build.gradle.kts ./build.gradle.kts
COPY backend/src ./src

RUN gradle --no-daemon clean installDist

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/build/install/telefam-backend/ ./

ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["/app/bin/telefam-backend"]
