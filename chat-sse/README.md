# Spring AI Streaming Chat SSE Example (`chat-sse`)

Spring AI의 `ChatClient.stream()`과 Server-Sent Events (SSE)를 활용하여 실시간으로 타자 치듯 응답을 스트리밍하고, 대화 맥락(ChatMemory)을 유지하는 예제 프로젝트입니다.

## 📌 주요 특징

- **`ChatClient.stream()` 스트리밍**: LLM의 응답 토큰이 생성되는 즉시 클라이언트로 푸시
- **Server-Sent Events (SSE)**: HTTP 단방향 스트리밍 프로토콜(`text/event-stream`)을 이용한 경량 실시간 전송
- **대화 맥락 유지 (`MessageChatMemoryAdvisor`)**: `conversationId`를 기반으로 이전 대화 내용을 기억하는 멀티턴 대화 지원
- **웹 UI 기본 제공**: 브라우저에서 `http://localhost:8082`로 접속하여 별도 설정 없이 ChatGPT 형태의 실시간 스트리밍 대화 테스트 가능

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행
```bash
./gradlew :chat-sse:bootRun
```
애플리케이션은 기본 포트 `8082`에서 실행됩니다.

### 3. 브라우저에서 테스트
브라우저를 열고 `http://localhost:8082`로 접속하면 실시간 채팅 UI가 나타납니다.

---

## 📡 API 명세 및 Curl 호출 예시

- **URL**: `GET /api/chat/stream?message={메시지}&conversationId={세션ID}`
- **Headers**: `Accept: text/event-stream`
- **Curl 예시**:
```bash
curl -N "http://localhost:8082/api/chat/stream?message=스프링AI에대해알려줘&conversationId=session-1"
```
`-N` 옵션(버퍼링 비활성화)을 주면 터미널에서도 실시간으로 토큰 단위 응답 스트림을 확인할 수 있습니다:
```
data:스
data:프
data:링
data: AI
...
```
