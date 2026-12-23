# render-spring-ai

Spring Boot 4 + Spring MVC + Thymeleaf 기반의 Render 배포 실습 프로젝트입니다.
루트 경로(`/`)에서 Groq API를 이용해 오늘의 점심 메뉴를 추천받을 수 있습니다.

## 기술 스택

- Java 21
- Spring Boot 4.0.10
- Gradle 8.14.3 (Groovy DSL)
- Spring MVC, Thymeleaf, RestClient
- Groq OpenAI-compatible Chat Completions API (`openai/gpt-oss-120b`)
- Docker (Multi-stage build), GitHub Actions, GHCR

Spring AI나 OpenAI SDK 없이 Spring의 `RestClient`로 HTTP 요청을 직접 전송합니다.

## 동작 방식

1. `GET /`: Thymeleaf 추천 페이지 표시 (API 호출 없음).
2. `POST /recommend`: 서버가 `https://api.groq.com/openai/v1/chat/completions`에 Bearer 인증으로 요청.
3. 응답 JSON에서 메뉴명, 설명, 추천 이유를 추출해 화면 표시.
4. POST 이후 리다이렉트하므로 새로고침으로 인한 중복 API 호출을 피합니다.

Groq API 참고: https://console.groq.com/docs/openai

## 환경변수

| 이름 | 설명 |
| --- | --- |
| `GROQ_API_KEY` | Groq API 키 (메뉴 추천에 필요) |
| `PORT` | 서버 포트 (Render 제공, 로컬 기본 8080, Docker 기본 10000) |

키는 서버 실행 환경에서만 전달합니다. Git에 커밋하거나 Docker 이미지에 포함하지 마세요.
API 키 없이도 페이지는 열리지만 추천 요청 시 설정 안내가 표시됩니다.

## 로컬 실행

Windows (PowerShell):

```powershell
$env:GROQ_API_KEY = "your-groq-api-key"
.\gradlew.bat bootRun
```

Linux / macOS:

```bash
export GROQ_API_KEY="your-groq-api-key"
./gradlew bootRun
```

기본 접속 주소: http://localhost:8080

테스트 및 실행 JAR 빌드 (실제 API 키 없이 실행):

```bash
./gradlew test bootJar
java -jar build/libs/app.jar
```

## Docker 실행

```bash
docker build -t render-spring-ai .
docker run --rm -p 10000:10000 -e GROQ_API_KEY render-spring-ai
```

접속 주소: http://localhost:10000

환경에 GROQ_API_KEY가 먼저 설정되어 있어야 메뉴 추천이 동작합니다.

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
| Environment Variable | GROQ_API_KEY |

Dockerfile에서 Gradle로 테스트 및 JAR 빌드를 수행한 뒤, JRE 이미지에서 애플리케이션을 실행합니다.

GHCR 이미지로 배포하는 경우 `ghcr.io/crc1217dev/render-spring-ai:latest`를 사용합니다.
`main`에 푸시하면 GitHub Actions가 이미지를 빌드하여 게시합니다.
최초 게시된 GHCR 패키지는 필요에 따라 Package settings에서 Public으로 전환해야 합니다.

공개 웹 서비스에서는 추천 요청이 API 사용량으로 집계됩니다. 실습용으로 인증이나 서버 측 요청 제한은 적용하지 않았습니다. 운영 시에는 별도의 요청 제한을 검토하세요.
