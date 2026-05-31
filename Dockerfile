# ── Stage 1: 构建前端 ──
FROM node:18-alpine AS frontend-builder
WORKDIR /app/frontend
COPY frontend/package.json ./
RUN npm install
COPY frontend/ ./
RUN npm run build
# 产出 /app/frontend/dist

# ── Stage 2: 构建后端 ──
FROM maven:3.9-eclipse-temurin-17-alpine AS backend-builder
WORKDIR /app/backend
COPY backend/pom.xml ./
RUN mvn dependency:go-offline -B
COPY backend/src ./src
# 将前端产物复制到 Spring Boot 静态资源目录
COPY --from=frontend-builder /app/frontend/dist /app/backend/src/main/resources/static
RUN mvn package -DskipTests -B
# 产出 /app/backend/target/*.jar

# ── Stage 3: 运行镜像 ──
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=backend-builder /app/backend/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
