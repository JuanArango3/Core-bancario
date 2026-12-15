FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml lombok.config ./
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 sh mvnw -B -ntp -DskipTests package
# Separa el jar en capas
RUN java -Djarmode=tools -jar target/ms-clientes-*.jar extract --layers --launcher --destination capas



FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /app/capas/dependencies/ ./
COPY --from=build /app/capas/spring-boot-loader/ ./
COPY --from=build /app/capas/snapshot-dependencies/ ./
COPY --from=build /app/capas/application/ ./
USER app
EXPOSE 8081
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
