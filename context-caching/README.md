# Gemini Context Caching Example (`context-caching`)

Spring AI 2.0.1의 `GoogleGenAiCachedContentService`와 `GoogleGenAiChatOptions.cachedContentName`을 활용하여, 대용량 문서를 Gemini 서버 측 캐시(`cachedContents`)에 한 번만 올려두고 이후 질문만 전송해 **입력 토큰 비용과 응답 지연을 줄이는** 예제 프로젝트입니다.

> 📝 대응 블로그 포스트: **포스트 16 — Gemini Context Caching을 활용한 대용량 문서 질의응답 비용 최적화**

## 📌 주요 특징

- **명시적 캐시(Explicit Caching) 생성**: `CachedContentRequest`로 문서 본문 + 시스템 지시문 + TTL을 캐시에 저장
- **캐시 기반 질의**: `GoogleGenAiChatOptions.builder().cachedContentName(name).useCachedContent(true)`로 문서 재전송 없이 질문만 전송
- **캐시 히트 토큰 확인**: `include-extended-usage-metadata: true` 설정 시 응답 `Usage`가 `GoogleGenAiUsage`로 반환되어 `cachedContentTokenCount`를 확인 가능
- **캐시 라이프사이클 관리**: 목록 조회, TTL 연장, 문서 변경 시 재생성(삭제 → 생성), 무효화(삭제)
- **비교 엔드포인트**: 캐시 없이 문서를 매번 전송하는 `/inline/ask`로 토큰 사용량·지연 시간 비교

```mermaid
sequenceDiagram
    participant C as Client
    participant S as Spring Boot
    participant G as Gemini API
    C->>S: POST /api/caches (대용량 문서)
    S->>G: caches.create(model, contents, systemInstruction, ttl)
    G-->>S: cachedContents/abc123
    loop 반복 질의
        C->>S: POST /api/caches/abc123/ask (질문만)
        S->>G: generateContent(cachedContent=abc123, 질문)
        G-->>S: 답변 + usage(cachedContentTokenCount)
    end
    C->>S: DELETE /api/caches/abc123 (문서 변경 시 무효화)
```

---

## ⚠️ 사전에 알아둘 제약 사항

| 항목 | 내용 |
| :--- | :--- |
| **최소 토큰 수** | 모델별로 다릅니다. 공식 문서 기준 Gemini 2.5 Flash / 2.5 Pro는 **2,048 토큰**, Gemini 3.x Flash 계열은 **4,096 토큰** 이상이어야 캐시를 생성할 수 있습니다. 최신 값은 [Context Caching 문서](https://ai.google.dev/gemini-api/docs/caching)를 확인하세요. |
| **지원 모델** | 명시적 캐시를 지원하는 모델에서만 동작하며, 캐시는 **생성할 때 지정한 모델에서만** 사용할 수 있습니다. 기본 모델(`gemini-3.5-flash-lite`)이 캐시를 지원하지 않으면 `spring.ai.google.genai.chat.model`을 지원 모델로 변경하세요. |
| **system instruction 충돌** | 캐시를 사용하는 요청에는 system instruction / tools를 함께 보낼 수 없습니다. 시스템 프롬프트는 캐시 생성 시 `systemInstruction`으로 넣어야 하므로 이 예제의 `ChatClient`에는 `defaultSystem`을 지정하지 않았습니다. |
| **TTL & 비용** | TTL 미지정 시 기본 1시간이며, 캐시는 **보관 시간(토큰 × 시간)에 따라 저장 비용**이 별도로 부과됩니다. 짧게 쓰고 바로 삭제하는 것이 원칙입니다. |
| **자동 캐시 옵션** | `auto-cache-threshold`, `auto-cache-ttl` 프로퍼티가 존재하지만 2.0.1의 `GoogleGenAiChatModel`은 이를 요청에 반영하지 않습니다. 이 예제는 명시적 캐시만 사용합니다. |

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행
```bash
./gradlew :context-caching:bootRun
```
애플리케이션은 기본 포트 `8095`에서 실행됩니다.

---

## 📡 API 사용 예시

### ① 캐시 생성 (텍스트 파일 업로드)
```bash
curl -s -X POST http://localhost:8095/api/caches/upload \
  -F "file=@./company-handbook.txt" \
  -F "systemInstruction=당신은 사내 규정 안내 담당자입니다. 문서에 근거해 답변하세요." \
  -F "ttlMinutes=30"
```
**응답 예시:**
```json
{
  "name": "cachedContents/abc123xyz",
  "displayName": "company-handbook.txt",
  "model": "models/gemini-3.5-flash-lite",
  "createTime": "2026-10-11T03:00:00Z",
  "expireTime": "2026-10-11T03:30:00Z",
  "remainingTtlSeconds": 1799,
  "totalTokenCount": 48210
}
```

JSON 본문으로도 생성할 수 있습니다:
```bash
jq -n --rawfile content ./company-handbook.txt \
  '{displayName: "handbook", content: $content, ttlMinutes: 30}' \
| curl -s -X POST http://localhost:8095/api/caches -H "Content-Type: application/json" -d @-
```

### ② 캐시 기반 질의 (경로에는 `cachedContents/` 뒤의 ID만 전달)
```bash
curl -s -X POST http://localhost:8095/api/caches/abc123xyz/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "연차 이월 규정을 요약해줘"}'
```
**응답 예시:**
```json
{
  "answer": "연차는 최대 5일까지 다음 해로 이월할 수 있으며 ...",
  "usage": {
    "promptTokens": 48228,
    "completionTokens": 154,
    "totalTokens": 48382,
    "cachedContentTokenCount": 48210
  },
  "elapsedMillis": 1240
}
```
`cachedContentTokenCount`만큼의 입력 토큰은 캐시 할인 단가로 과금됩니다.

### ③ 비교: 캐시 없이 문서 전체를 매번 전송
```bash
jq -n --rawfile content ./company-handbook.txt \
  '{content: $content, question: "연차 이월 규정을 요약해줘"}' \
| curl -s -X POST http://localhost:8095/api/caches/inline/ask -H "Content-Type: application/json" -d @-
```

### ④ 캐시 관리
```bash
# 목록
curl -s http://localhost:8095/api/caches
# 단건 조회
curl -s http://localhost:8095/api/caches/abc123xyz
# TTL 연장
curl -s -X PATCH http://localhost:8095/api/caches/abc123xyz/ttl -H "Content-Type: application/json" -d '{"ttlMinutes": 120}'
# 문서 변경 시 재생성 (기존 캐시 삭제 → 새 캐시 생성)
curl -s -X PUT http://localhost:8095/api/caches/abc123xyz -H "Content-Type: application/json" \
  -d '{"displayName": "handbook-v2", "content": "...", "ttlMinutes": 30}'
# 무효화(삭제)
curl -s -X DELETE http://localhost:8095/api/caches/abc123xyz
```

---

## 🧪 테스트

```bash
# 단위 테스트 (API 키 불필요, ChatModel / CachedContentService Mock)
./gradlew :context-caching:test

# 실제 Gemini 캐시 생성 → 질의 → 삭제 통합 테스트 (API 키가 있을 때만 실행)
SPRING_AI_GOOGLE_GENAI_API_KEY=... ./gradlew :context-caching:test --tests "*IntegrationTests"
```

## 🗂 핵심 클래스

| 클래스 | 역할 |
| :--- | :--- |
| `ContextCachingApplication` | `ChatClient`(defaultSystem 없음), `GoogleGenAiCachedContentService` 빈 등록 |
| `ContextCachingService` | 캐시 생성/조회/TTL 갱신/삭제, 캐시 기반 질의, 토큰 사용량 추출 |
| `ContextCachingController` | `/api/caches` REST 엔드포인트 |
