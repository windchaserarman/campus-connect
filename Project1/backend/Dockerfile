FROM maven:3.9.9-eclipse-temurin-17 as build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:17-jdk-jammy
WORKDIR /app
COPY --from=build /app/target/campusconnect-backend-1.0.0.jar ./campusconnect-backend.jar
EXPOSE 8080
CMD ["java", "-jar", "campusconnect-backend.jar"]
