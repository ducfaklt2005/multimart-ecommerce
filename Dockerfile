# ---- Giai đoạn 1: build bằng Maven ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw mvnw.cmd pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q -DskipTests package

# ---- Giai đoạn 2: chạy ứng dụng ----
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/multimart.jar app.jar
RUN mkdir -p /app/uploads
ENV APP_UPLOAD_DIR=/app/uploads
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
