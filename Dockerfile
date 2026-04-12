# Build stage
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

# Copy maven wrapper and pom
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline

# Copy source and build
COPY src ./src
RUN ./mvnw clean package -DskipTests

# Extraction stage
FROM eclipse-temurin:25-jdk AS extract
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
RUN java -Djarmode=layertools -jar app.jar extract

# Run stage
FROM eclipse-temurin:25-jre
WORKDIR /app

# Copy layers individually for better caching
COPY --from=extract /app/dependencies/ ./
COPY --from=extract /app/spring-boot-loader/ ./
COPY --from=extract /app/snapshot-dependencies/ ./
COPY --from=extract /app/application/ ./

# Aggregator will run on 8080 internally
EXPOSE 8080

# Use JarLauncher for layered JARs
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
