# render-spring-ai

Spring Boot 4 + Spring MVC + Thymeleaf 기반의 Render 배포 실습 프로젝트입니다.
루트 경로(`/`)에 접속하면 `hello render!`가 표시됩니다.

## 기술 스택

- Java 21
- Spring Boot 4.0.10
- Gradle 8.14.3 (Groovy DSL)
- Spring MVC, Thymeleaf
- Docker (Multi-stage build)

## 로컬 실행

Windows (PowerShell):

```powershell
.\gradlew.bat bootRun
```

Linux / macOS:

```bash
./gradlew bootRun
```

기본 접속 주소: http://localhost:8080

테스트 및 실행 JAR 빌드:

```bash
./gradlew test bootJar
java -jar build/libs/app.jar
```

## Docker 실행

```bash
docker build -t render-spring-ai .
docker run --rm -p 10000:10000 render-spring-ai
```

접속 주소: http://localhost:10000

## Render 배포

Render에서 New > Web Service를 선택하고 이 GitHub 저장소를 연결합니다.

| 항목 | 설정 |
| --- | --- |
| Branch | main |
| Language / Runtime | Docker |
| Root Directory | 기본값 (저장소 루트) |
| Dockerfile Path | ./Dockerfile |
| Docker Command | 비워 둠 (Dockerfile ENTRYPOINT 사용) |
| Health Check Path | / |

별도의 GitHub Actions 워크플로우나 Build / Start Command는 필요하지 않습니다.
Dockerfile에서 Gradle로 테스트 및 JAR 빌드를 수행한 뒤, JRE 이미지에서 애플리케이션을 실행합니다.
Render의 `PORT` 환경변수를 사용하고, Docker 기본값은 10000, 로컬 Gradle 실행 기본값은 8080입니다.
