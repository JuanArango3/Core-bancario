# syntax=docker/dockerfile:1

# --- Build: compila con el Maven Wrapper, la misma versión de Maven que en local ---
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
# Los tests se ejecutan aparte con ./mvnw verify.
# La caché conserva Maven y las dependencias entre builds.
RUN --mount=type=cache,target=/root/.m2 sh mvnw -B -ntp -DskipTests package
# Separa el jar en capas: al cambiar solo el código, las dependencias no se vuelven a copiar
RUN java -Djarmode=tools -jar target/api-gateway-*.jar extract --layers --launcher --destination capas

# --- Ejecución: solo el JRE y la aplicación, con un usuario sin privilegios ---
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /app/capas/dependencies/ ./
COPY --from=build /app/capas/spring-boot-loader/ ./
COPY --from=build /app/capas/snapshot-dependencies/ ./
COPY --from=build /app/capas/application/ ./
USER app
EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
