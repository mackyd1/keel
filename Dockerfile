FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY src src
RUN chmod +x mvnw && ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 keel
COPY --from=build /src/target/keel-1.0.0.jar app.jar
USER keel
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
