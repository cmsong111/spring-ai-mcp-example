# Spring AI Tool Search Example (`tool-search`)

등록된 도구가 많아질수록 매 요청마다 전체 도구의 JSON Schema가 프롬프트에 실리면서 토큰 비용이 늘고 모델의 도구 선택도 흐려집니다.
이 예제는 Spring AI 2.0의 **`ToolSearchToolCallingAdvisor`**로 20개 도구 중 **질문과 관련된 도구만 동적으로 주입**하고, 정적 등록 방식과 토큰 사용량을 비교합니다.

> 📝 블로그 포스트 11: **Spring AI ToolCallingAdvisor와 동적 툴 검색(Dynamic Tool Discovery) 최적화**

## 📌 주요 특징

- **`ToolCallingAdvisor`**: Spring AI 2.0부터 도구 호출 루프를 Advisor 체인 안에서 실행합니다. `ChatClient`에 자동 등록됩니다.
- **`ToolSearchToolCallingAdvisor`**: `ToolCallingAdvisor`를 대체합니다. 처음에는 `toolSearchTool` 하나만 모델에게 노출하고, 모델이 검색한 도구만 다음 반복에 주입합니다.
- **`ToolIndex` 구현체**: `RegexToolIndex`(의존성 없음) / `LuceneToolIndex`(BM25 키워드 검색, **이 예제의 선택**) / `VectorToolIndex`(VectorStore 의미 검색)
- **안전장치**: `spring.ai.tools.limits.*`로 도구별·전체 호출 횟수를 제한하고, 세션별 도구 인덱스는 LRU + TTL 정책으로 정리합니다.
- **반복별 추적**: `ToolTraceAdvisor`가 도구 호출 루프의 매 반복마다 "모델에게 전달된 도구 목록"과 토큰 사용량을 기록합니다.

```mermaid
sequenceDiagram
    participant C as ChatClient
    participant A as ToolSearchToolCallingAdvisor
    participant G as Gemini
    participant I as LuceneToolIndex
    C->>A: 질문 + 20개 도구
    A->>I: 세션별 도구 설명 색인
    A->>G: ① toolSearchTool 1개만 노출
    G-->>A: toolSearchTool("택배 운송장 추적")
    A->>I: 검색
    I-->>A: [trackParcel, ...]
    A->>G: ② toolSearchTool + trackParcel 노출
    G-->>A: trackParcel("4021-5678-0002")
    A->>G: ③ 도구 결과 전달
    G-->>C: 최종 답변
```

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행
```bash
./gradlew :tool-search:bootRun
```
애플리케이션은 기본 포트 `8090`에서 실행됩니다.

---

## 📡 API 명세 및 Curl 호출 예시

| 엔드포인트 | 설명 |
| :--- | :--- |
| `GET /api/tool-search/static?question=` | 20개 도구 전체를 정적 등록 |
| `GET /api/tool-search/dynamic?question=&sessionId=` | 도구 검색 기반 동적 주입 (`sessionId` 생략 시 매 요청 새 세션) |
| `GET /api/tool-search/compare?question=` | 같은 질문으로 두 방식을 연속 실행해 비교 |

```bash
curl -G "http://localhost:8090/api/tool-search/compare" \
  --data-urlencode "question=운송장 4021-5678-0002 택배 지금 어디쯤이야?"
```
```json
{
  "question": "운송장 4021-5678-0002 택배 지금 어디쯤이야?",
  "static": {
    "mode": "static",
    "registeredToolCount": 20,
    "iterations": [
      { "toolsSentToModel": ["getOrderStatus", "cancelOrder", "... 20개"], "promptTokens": 0, "completionTokens": 0 },
      { "toolsSentToModel": ["getOrderStatus", "cancelOrder", "... 20개"], "promptTokens": 0, "completionTokens": 0 }
    ],
    "totalPromptTokens": 0
  },
  "dynamic": {
    "mode": "dynamic",
    "iterations": [
      { "toolsSentToModel": ["toolSearchTool"] },
      { "toolsSentToModel": ["toolSearchTool", "trackParcel"] },
      { "toolsSentToModel": ["toolSearchTool", "trackParcel"] }
    ],
    "totalPromptTokens": 0
  }
}
```
> 토큰 수는 실제 호출 시 Gemini가 반환한 사용량으로 채워집니다. 동적 방식은 도구 검색 단계만큼 반복 횟수가 1회 늘지만, 반복마다 전달되는 도구 스키마가 크게 줄어듭니다. 도구 수가 많을수록 차이가 커집니다.

---

## ⚙️ 설정

```kotlin
ToolSearchToolCallingAdvisor.builder()
    .toolCallingManager(toolCallingManager)
    .toolIndex(LuceneToolIndex(0.25f))   // 최소 점수 임계값
    .maxResults(3)                        // 검색 1회당 최대 도구 수
    .evictionStrategy(CompositeEvictionStrategy(LruEvictionStrategy(500), TtlEvictionStrategy(Duration.ofMinutes(30))))
    .build()
```

```yaml
spring:
  ai:
    tools:
      limits:
        max-calls-per-tool-default: 3
        max-total-tool-calls: 10
        max-calls-per-tool:
          toolSearchTool: 5
        on-limit-exceeded: return-error-response   # 또는 throw
```

- `ToolSearchToolCallingAdvisor`는 세션 ID별로 도구 인덱스를 관리하므로 요청마다 `ChatMemory.CONVERSATION_ID` advisor 파라미터를 반드시 전달해야 합니다.
- Spring AI 2.0.1에는 "최대 반복 횟수(max iterations)" 옵션이 따로 없고, 위 `limits`(도구 호출 횟수 제한)가 무한 루프를 막는 안전장치 역할을 합니다.
- 자동 구성(`spring.ai.chat.client.tool-search-advisor.enabled=true`)을 쓰면 모든 `ChatClient`에 적용됩니다. 이 예제는 비교를 위해 Advisor를 직접 생성해 `dynamicChatClient`에만 적용했습니다.

---

## 🧪 테스트

```bash
./gradlew :tool-search:test
```

| 테스트 | 내용 |
| :--- | :--- |
| `ToolSearchFlowTests` | 도구 호출을 흉내 내는 가짜 `ChatModel`로 정적(20개 전달) vs 동적(`toolSearchTool` → `trackParcel` 주입) 흐름 검증 (API 키 불필요) |
| `ToolSearchIntegrationTests` | 실제 Gemini로 두 방식의 토큰 사용량 비교 (`SPRING_AI_GOOGLE_GENAI_API_KEY` 필요) |
