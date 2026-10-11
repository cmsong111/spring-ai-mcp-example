# Spring AI Chat Memory with Redis Example (`chat-memory-redis`)

Spring AI의 `MessageChatMemoryAdvisor`와 Redis 기반 `RedisChatMemoryRepository`로 서버 재기동 후에도 유지되는 멀티턴 대화 세션을 구현하는 예제입니다.

> 📝 대응 포스트: **포스트 4. MessageChatMemoryAdvisor와 Redis를 활용한 멀티턴 대화 세션 관리**

## 📌 주요 특징

- **`MessageChatMemoryAdvisor`**: 요청마다 과거 대화를 불러와 프롬프트에 끼워 넣고, 응답 후 USER/ASSISTANT 메시지를 저장
- **Redis 영속화 (`spring-ai-starter-model-chat-memory-repository-redis`)**: 인메모리 방식과 달리 서버를 재기동해도 대화가 남음
- **세션 격리**: `ChatMemory.CONVERSATION_ID` 파라미터(`conversationId`)별로 대화가 분리됨
- **슬라이딩 윈도우 (`MessageWindowChatMemory`)**: 대화별 최근 N개 메시지만 유지하여 프롬프트 토큰 비용을 제어
- **대화 이력 조회/삭제 API**, Docker Compose로 Redis 자동 기동

---

## 🏗 동작 구조

```mermaid
sequenceDiagram
    participant C as Client
    participant A as MessageChatMemoryAdvisor
    participant M as MessageWindowChatMemory
    participant R as Redis
    participant G as Gemini

    C->>A: prompt(user) + conversationId
    A->>M: get(conversationId)
    M->>R: FT.SEARCH (chat-memory-idx)
    R-->>A: 과거 메시지
    A->>G: SYSTEM + 과거 메시지 + USER
    G-->>A: ASSISTANT
    A->>M: add(USER, ASSISTANT)
    M->>R: 윈도우 초과분 제거 후 JSON.SET
    A-->>C: 응답
```

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행
```bash
./gradlew :chat-memory-redis:bootRun
```
- `spring-boot-docker-compose`가 모듈의 `compose.yaml`을 감지해 **Redis 8 컨테이너를 자동으로 기동**합니다 (Docker 필요, 로컬 `6379` 포트 사용).
- 애플리케이션은 기본 포트 `8083`에서 실행됩니다.

> `RedisChatMemoryRepository`는 Redis Query Engine(`FT.*`)과 JSON(`JSON.*`) 명령을 사용합니다.
> Redis 8(Open Source)에는 두 기능이 기본 포함되어 있으며, Redis 7 이하라면 `redis/redis-stack` 이미지가 필요합니다.

---

## ⚙️ 설정 (`application.yaml`)

```yaml
spring:
  ai:
    chat:
      memory:
        repository:
          redis:
            host: localhost
            port: 6379
            key-prefix: "chat-memory:"
            index-name: chat-memory-idx
            time-to-live: 24h

app:
  chat-memory:
    max-messages: 10   # 슬라이딩 윈도우 크기
```

> ⚠️ 자동 구성의 `RedisChatMemoryRepository` 빈은 **`ChatMemory` 빈이 이미 있으면 생성되지 않습니다** (`@ConditionalOnMissingBean`).
> 윈도우 크기를 지정하려고 `ChatMemory` 빈을 직접 등록하면 리포지토리도 직접 등록해야 합니다. (`ChatMemoryConfig` 참고)
> 이 처리를 빠뜨리면 조용히 `InMemoryChatMemoryRepository`로 대체되어 재기동 시 대화가 사라집니다.

---

## 📡 API 명세 및 Curl 호출 예시

### 1. 멀티턴 대화 (동기)
```bash
curl -X POST "http://localhost:8083/api/conversations/user-1/messages" \
  -H "Content-Type: application/json" \
  -d '{"message": "내 이름은 김남주야. 기억해둬."}'

curl -X POST "http://localhost:8083/api/conversations/user-1/messages" \
  -H "Content-Type: application/json" \
  -d '{"message": "내 이름이 뭐라고?"}'
```
```json
{
  "conversationId": "user-1",
  "reply": "김남주님이라고 하셨어요!",
  "storedMessages": 4,
  "maxMessages": 10
}
```

### 2. 멀티턴 대화 (SSE 스트리밍)
```bash
curl -N -G "http://localhost:8083/api/conversations/user-1/stream" --data-urlencode "message=방금 내가 뭐라고 했지?"
```

### 3. 대화 이력 조회 / 세션 목록 / 삭제
```bash
curl "http://localhost:8083/api/conversations/user-1/messages"
curl "http://localhost:8083/api/conversations"
curl -X DELETE "http://localhost:8083/api/conversations/user-1"
```

### 4. Redis CLI로 저장 내용 확인
```bash
docker compose -f chat-memory-redis/compose.yaml exec redis redis-cli
> KEYS chat-memory:user-1:*
> JSON.GET chat-memory:user-1:<timestamp>
> FT.SEARCH chat-memory-idx "@conversation_id:{user\-1}"
```

---

## 🧪 테스트

```bash
./gradlew :chat-memory-redis:test
```

| 테스트 | 필요 조건 | 내용 |
| :--- | :--- | :--- |
| `ChatMemoryServiceTests` | 없음 | 인메모리 리포지토리로 슬라이딩 윈도우, 세션 격리, 이력 삭제 검증 |
| `RedisChatMemoryRepositoryTests` | Docker | Testcontainers Redis 8로 재기동 후 복원, 윈도우 초과분 Redis 삭제, 세션 격리 검증 |
| `ChatMemoryRedisIntegrationTests` | Docker + API 키 | 실제 Gemini로 이름 기억 멀티턴 대화 및 세션 간 비공유 검증 |
