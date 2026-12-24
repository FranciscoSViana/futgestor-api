# FutGestor API - imagem para Cloud Run (ou qualquer host de contêiner).
# Build em duas etapas: JDK compila o jar, JRE roda. Versões do Java fixadas na linha 25 (a mesma do projeto).
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY . .
# gradlew pode chegar com fim de linha do Windows (CRLF); no Linux isso quebra o script.
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew
RUN ./gradlew --no-daemon bootJar -x test \
    && cp "$(ls build/libs/*.jar | grep -v -- '-plain' | head -n 1)" /workspace/app.jar

FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 --no-create-home app
WORKDIR /app
COPY --from=build /workspace/app.jar /app/app.jar
USER app
ENV TZ=UTC \
    SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
# O Cloud Run entrega a porta na variável PORT; o application.yml já lê server.port=${PORT:8080}.
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
