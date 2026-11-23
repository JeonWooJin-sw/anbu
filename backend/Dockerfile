# 1단계: JDK로 실행 파일(jar)을 만든다
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon bootJar

# 2단계: JRE만 담아 작게 실행한다. 로컬과 AWS에서 같은 이미지를 쓴다
FROM eclipse-temurin:21-jre
RUN groupadd --system anbu && useradd --system --gid anbu anbu
# 녹음·질문 음성 저장 위치(ANBU_STORAGE_DIR). 새 이름 붙은 볼륨은 이 폴더의 소유자를 물려받는다
RUN mkdir -p /data && chown anbu:anbu /data
WORKDIR /app
COPY --from=build /workspace/build/libs/*.jar app.jar
USER anbu
ENV TZ=UTC
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
