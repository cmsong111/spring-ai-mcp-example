# Spring AI Google Search Grounding Example (`search-grounding`)

Gemini의 **Google Search Grounding**으로 학습 컷오프 이후의 최신 정보를 실시간 웹 검색으로 보강하고, 답변의 근거가 된 **출처(제목/URL), 실행된 검색 쿼리, 문장별 인용 정보**를 함께 반환하는 예제 프로젝트입니다.

> 📝 블로그 포스트 10: **Google Search Grounding을 활용한 Gemini 실시간 웹 검색 및 출처 메타데이터 연동**

## 📌 주요 특징

- **Spring AI 옵션으로 Grounding 활성화**: `GoogleGenAiChatOptions.builder().googleSearchRetrieval(true)`
- **서버 측 도구 호출 내역**: `includeServerSideToolInvocations(true)` 지정 시 `AssistantMessage` 메타데이터의 `serverSideToolInvocations`로 Google Search 호출 내역 노출 (Gemini Developer API 전용)
- **출처 메타데이터 추출**: Spring AI 자동 구성이 등록한 `com.google.genai.Client` 빈으로 SDK를 직접 호출해 `groundingMetadata`(groundingChunks, groundingSupports, webSearchQueries, searchEntryPoint)를 추출
- **환각 방지 정책**: `strict=true`이면 출처가 하나도 없는 답변을 안내 문구로 대체

> ⚠️ **Spring AI 2.0.1 기준 한계**: `GoogleGenAiChatModel`은 응답의 `groundingMetadata`를 `ChatResponse`로 매핑하지 않습니다.
> 따라서 출처 URL·인용 정보가 필요하면 이 예제처럼 같은 `Client` 빈으로 SDK를 직접 호출해야 합니다.

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행
```bash
./gradlew :search-grounding:bootRun
```
애플리케이션은 기본 포트 `8089`에서 실행됩니다.

---

## 📡 API 명세 및 Curl 호출 예시

### ① 출처 메타데이터 포함 답변 (SDK 직접 호출)
- **URL**: `GET /api/search/grounded?question={질문}&strict={true|false}`
```bash
curl -G "http://localhost:8089/api/search/grounded" \
  --data-urlencode "question=이번 주 IT 업계 주요 뉴스 알려줘" \
  --data-urlencode "strict=true"
```
```json
{
  "answer": "이번 주 IT 업계에서는 ...",
  "grounded": true,
  "webSearchQueries": ["이번 주 IT 뉴스"],
  "sources": [
    { "index": 0, "title": "example.com", "uri": "https://vertexaisearch.cloud.google.com/grounding-api-redirect/...", "domain": "example.com" }
  ],
  "citations": [
    { "text": "이번 주 IT 업계에서는 ...", "sourceIndices": [0], "confidenceScores": [0.91] }
  ],
  "searchEntryPointHtml": "<style>...</style><div class=\"container\">...</div>"
}
```

| 필드 | 설명 |
| :--- | :--- |
| `grounded` | 출처가 하나 이상 연결되었는지 여부 |
| `sources[].uri` | Google의 grounding 리다이렉트 URL (원본 페이지로 이동) |
| `citations` | 답변 문장(segment)과 근거 출처 인덱스 매핑 |
| `searchEntryPointHtml` | Google 검색 추천 칩 HTML. Grounding 결과를 사용자에게 노출할 때 함께 표시해야 합니다 ([Google 정책](https://ai.google.dev/gemini-api/docs/grounding/search-suggestions)) |

### ② Spring AI ChatClient 방식
- **URL**: `GET /api/search/chat-client?question={질문}&includeToolInvocations={true|false}`
```bash
curl -G "http://localhost:8089/api/search/chat-client" \
  --data-urlencode "question=오늘 원달러 환율 알려줘" \
  --data-urlencode "includeToolInvocations=true"
```

---

## 🧪 테스트

```bash
./gradlew :search-grounding:test
```

| 테스트 | 내용 |
| :--- | :--- |
| `GroundingMetadataMapperTests` | SDK 응답 객체를 직접 만들어 출처/쿼리/인용 추출과 strict 정책 검증 (API 키 불필요) |
| `ChatClientGroundingOptionsTests` | 가짜 `ChatModel`로 `googleSearchRetrieval` 옵션이 요청에 담기고 `serverSideToolInvocations`를 추출하는지 검증 (API 키 불필요) |
| `SearchGroundingIntegrationTests` | 실제 Gemini Grounding 호출 검증 (`SPRING_AI_GOOGLE_GENAI_API_KEY` 필요) |
