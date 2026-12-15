# Imagen de producción de Recuca (DEC-042, DEC-210): un solo servicio con la
# API de Spring Boot y el Angular compilado. Se construye en tres etapas para
# que la imagen final lleve solo el JRE, el .jar y los archivos de la web.

# 1 · Angular
FROM node:24-alpine AS web
WORKDIR /web
COPY frontend/recuca-web/package.json frontend/recuca-web/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/recuca-web/ ./
RUN npx ng build --configuration production

# 2 · Backend
FROM eclipse-temurin:21-jdk AS api
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY backend backend
RUN chmod +x mvnw && ./mvnw -q -B -DskipTests -pl backend/recuca-arranque -am package \
 && cp backend/recuca-arranque/target/recuca-arranque-*.jar /recuca.jar

# 3 · Ejecución
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 recuca
WORKDIR /app
COPY --from=api /recuca.jar /app/recuca.jar
COPY --from=web /web/dist/recuca-web/browser /app/web
ENV RECUCA_WEB_ESTATICOS=/app/web \
    RECUCA_ALMACENAMIENTO_TIPO=s3 \
    TZ=America/Bogota \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
USER recuca
EXPOSE 8080
CMD ["java", "-jar", "/app/recuca.jar"]
