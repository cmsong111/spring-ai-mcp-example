# Spring AI Examples Collection

> Spring AI의 다양한 핵심 기능과 실전 활용 패턴을 모아놓은 멀티모듈 예제 레포지토리입니다.

---

## 📂 모듈별 예제 목록

| 모듈 디렉토리 | 설명 | 핵심 기술 | 기본 포트 | 상세 가이드 |
| :--- | :--- | :--- | :---: | :---: |
| [**`generate-text`**](./generate-text) | 기본 텍스트 생성 & 구조화된 출력 (DTO 매핑) | `ChatClient`, `system`, Structured Output | `8081` | [README](./generate-text/README.md) |
| [**`chat-sse`**](./chat-sse) | 실시간 스트리밍 대화 (SSE) & 대화 메모리 (웹 UI 포함) | `ChatClient.stream()`, SSE, `MessageChatMemoryAdvisor` | `8082` | [README](./chat-sse/README.md) |
| [**`mcp-server-stdio`**](./mcp-server-stdio) | Spring AI MCP(Model Context Protocol) STDIO 서버 예제 | `@Tool`, `ToolCallbackProvider`, Spring Data JPA | STDIO | [README](./mcp-server-stdio/README.md) |

---

## 🛠 기술 스택 & 개발 환경

- **Language**: Kotlin 2.3.21
- **JDK**: Java 25 (Temurin 25.0.4.1)
- **Framework**: Spring Boot 4.1.1
- **AI Engine**: Spring AI 2.0.1 (`spring-ai-starter-model-google-genai`)
- **Default Model**: `gemini-3.5-flash-lite`
- **Build Tool**: Gradle 9.7.1 (Multi-Module Project)

---

## ⚙️ 사전 설정 (환경 변수)

모든 예제 모듈은 **Google Gemini (GenAI)**를 사용하도록 구성되어 있습니다.
터미널에서 Spring AI 표준 환경 변수인 `SPRING_AI_GOOGLE_GENAI_API_KEY`를 설정해 주세요:

```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

---

## 🚀 실행 및 빌드 방법

### 1. 전체 프로젝트 빌드 & 테스트
```bash
./gradlew build
```

### 2. 특정 예제 모듈 실행

#### ① 텍스트 생성 & 구조화된 출력 예제
```bash
./gradlew :generate-text:bootRun
# 브라우저/curl 테스트: http://localhost:8081/api/generate?prompt=Spring AI란 무엇인가요?
```

#### ② 실시간 스트리밍 채팅 (SSE & 웹 UI) 예제
```bash
./gradlew :chat-sse:bootRun
# 웹 브라우저에서 바로 실시간 타이핑 테스트 가능: http://localhost:8082
```

#### ③ MCP STDIO 서버 예제
```bash
./gradlew :mcp-server-stdio:bootJar
# 생성된 jar 파일을 Claude Desktop 설정에 등록하여 사용
```

---

## ➕ 새로운 예제 모듈 추가 가이드

이 프로젝트는 루트 `build.gradle.kts`에 Kotlin, Java 25, Spring Boot, Spring AI BOM 등 공통 설정이 구성되어 있습니다:

1. **`settings.gradle.kts`에 모듈 등록**:
   ```kotlin
   include("your-new-example")
   ```
2. **새 모듈 폴더 생성 및 `build.gradle.kts` 작성**:
   ```kotlin
   // your-new-example/build.gradle.kts
   dependencies {
       implementation("org.springframework.boot:spring-boot-starter-web")
       implementation("org.springframework.ai:spring-ai-starter-model-google-genai")
   }
   ```
3. `src/main/resources/application.yaml` 및 `src/main/kotlin` 소스 작성 후 바로 실행할 수 있습니다.
