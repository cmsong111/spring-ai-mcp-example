# Spring AI Streaming Chat SSE Example (`chat-sse`)

Spring AI의 `ChatClient.stream()`과 Server-Sent Events (SSE)를 활용하여 실시간으로 타자 치듯 응답을 스트리밍하고, 대화 맥락(ChatMemory)을 유지하는 예제 프로젝트입니다.

> 📝 대응 포스트: **포스트 3. WebFlux와 SSE(Server-Sent Events)를 활용한 Gemini 실시간 스트리밍 채팅 구현**

## 📌 주요 특징

- **`ChatClient.stream()` 스트리밍**: LLM의 응답 토큰이 생성되는 즉시 클라이언트로 푸시
- **Server-Sent Events (SSE)**: HTTP 단방향 스트리밍 프로토콜(`text/event-stream`)을 이용한 경량 실시간 전송
- **대화 맥락 유지 (`MessageChatMemoryAdvisor`)**: `conversationId`를 기반으로 이전 대화 내용을 기억하는 멀티턴 대화 지원
- **`Flux` 반환 vs `SseEmitter` 비교**: 같은 스트림을 Reactor 방식과 MVC 전통 방식 두 엔드포인트로 제공
- **업스트림 조기 취소**: 브라우저 닫기·새로고침·중지 버튼으로 연결이 끊기면 구독 취소가 Gemini 호출까지 전파되어 토큰 생성이 중단 (`doOnCancel` 로그로 확인)
- **StepVerifier 단위 테스트**: mock `ChatModel`로 토큰 순서, 취소 전파, 대화 메모리 누적을 검증 (API 키 불필요)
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

### SseEmitter 비교 엔드포인트
- **URL**: `GET /api/chat/emitter?message={메시지}&conversationId={세션ID}`
```bash
curl -N "http://localhost:8082/api/chat/emitter?message=스프링AI에대해알려줘&conversationId=session-1"
```

| 구분 | `Flux<String>` 반환 (`/stream`) | `SseEmitter` (`/emitter`) |
| :--- | :--- | :--- |
| 이벤트 변환 | Spring MVC가 각 요소를 `data:` 이벤트로 자동 변환 | `emitter.send()`로 직접 전송 |
| 연결 종료 처리 | 쓰기 실패 시 Spring이 구독을 자동 취소 | `onTimeout`/`onError`/`onCompletion`에서 `Disposable.dispose()` 직접 호출 |
| 타임아웃 | `spring.mvc.async.request-timeout` | `SseEmitter(timeout)` 생성자 |

---

## 🛑 연결 라이프사이클 (업스트림 취소)

웹 UI에서 스트리밍 중 **중지** 버튼을 누르거나 탭을 닫으면 `EventSource.close()`로 연결이 끊깁니다.
서버는 다음 토큰을 쓰다가 실패를 감지하고 구독을 취소하며, 취소 신호가 `ChatClient` → `GoogleGenAiChatModel`까지 전파됩니다.

```
INFO  ... ChatSseService : [sess-abc1234] 클라이언트 연결 종료 - 업스트림 스트림 취소
```

> ⚠️ SSE 명세상 브라우저는 `data:` 뒤의 **공백 한 칸을 제거**합니다. 토큰이 공백으로 시작하면(`" AI"`) 화면에서 띄어쓰기가 사라질 수 있으므로,
> 실서비스에서는 `{"content":" AI"}`처럼 JSON으로 감싸 전송하는 방식을 권장합니다.

---

## 🧪 테스트

```bash
./gradlew :chat-sse:test
```

| 테스트 | 내용 |
| :--- | :--- |
| `ChatSseServiceTests` | StepVerifier로 토큰 순서, `thenCancel()` 시 업스트림 취소 전파, 같은 세션의 대화 누적 검증 (API 키 불필요) |
| `ChatSseIntegrationTests` | 실제 Gemini 스트리밍 및 멀티턴 기억 검증 (`SPRING_AI_GOOGLE_GENAI_API_KEY` 필요) |
