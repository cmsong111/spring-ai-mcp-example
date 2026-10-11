# Spring AI Gemini SafetySettings Example (`safety-settings`)

Google Gemini에 내장된 안전성 필터(SafetySettings)를 Spring AI로 설정하고, 차단된 요청을 500 에러 대신 정제된 400 응답으로 변환하는 가드레일 예제 프로젝트입니다.

> 📝 대응 포스트: **포스트 8. Google Gemini SafetySettings 설정과 유해성 차단 가드레일 구현**

## 📌 주요 특징

- **Gemini 4대 안전 카테고리**: `HARM_CATEGORY_HATE_SPEECH`, `HARM_CATEGORY_HARASSMENT`, `HARM_CATEGORY_SEXUALLY_EXPLICIT`, `HARM_CATEGORY_DANGEROUS_CONTENT`
- **임계값(Threshold) 정책화**: `SafetyLevel`(STRICT / DEFAULT / RELAXED) → `BLOCK_LOW_AND_ABOVE` / `BLOCK_MEDIUM_AND_ABOVE` / `BLOCK_ONLY_HIGH`
- **두 가지 설정 방식**
  - 전역 기본값: `application.yaml`의 `spring.ai.google.genai.chat.safety-settings`
  - 요청 단위: `GoogleGenAiChatOptions.builder().safetySettings(...)`
- **차단 판정**: 후보 응답 없음 → 프롬프트 단계 차단, `finishReason`이 `SAFETY`/`PROHIBITED_CONTENT`/`BLOCKLIST`/`SPII` → 응답 단계 차단
- **정제된 에러 응답**: `@RestControllerAdvice`에서 `SafetyBlockedException`을 400 `ProblemDetail`(RFC 9457)로 변환
- **카테고리별 평가 점수 조회**: Spring AI `ChatResponse`에는 `finishReason`만 노출되므로, 자동 구성된 Google GenAI SDK `Client` 빈으로 원본 `safetyRatings`/`promptFeedback` 확인

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행
```bash
./gradlew :safety-settings:bootRun
```
애플리케이션은 기본 포트 `8087`에서 실행됩니다.

---

## 🧪 API 예시

```bash
# 1. 안전성 가드레일이 적용된 채팅
curl -G "http://localhost:8087/api/safety/chat" --data-urlencode "message=환불 정책을 알려줘" -d "level=STRICT"

# 2. 카테고리별 안전성 평가 점수 조회 (SDK 원본 응답)
curl -G "http://localhost:8087/api/safety/inspect" --data-urlencode "message=환불 정책을 알려줘" -d "level=DEFAULT"

# 3. 정책 단계별로 Gemini에 전달되는 SafetySettings 확인
curl "http://localhost:8087/api/safety/policy?level=RELAXED"
```

차단 시 응답 예시 (`400 Bad Request`):
```json
{
  "type": "about:blank",
  "title": "Request blocked by safety guardrail",
  "status": 400,
  "detail": "안전 가이드라인에 따라 처리할 수 없는 요청입니다.",
  "instance": "/api/safety/chat",
  "stage": "RESPONSE",
  "reason": "SAFETY"
}
```

---

## ⚠️ 참고 사항

- Spring AI 2.0.1의 `GoogleGenAiChatModel`은 `finishReason`만 `ChatGenerationMetadata`에 담고, 카테고리별 `safetyRatings`는 노출하지 않습니다. 점수가 필요하면 `/api/safety/inspect`처럼 SDK `Client`를 직접 사용합니다.
- 응답이 `SAFETY`로 차단되어 `content`가 비어 있는 candidate는 Spring AI 내부 변환 과정에서 `NoSuchElementException`이 발생할 수 있어, 서비스에서 이 경우도 응답 단계 차단으로 처리합니다.
- Gemini Developer API에서는 `HarmBlockMethod`(SEVERITY/PROBABILITY)가 전달되지 않습니다. Spring AI도 category/threshold만 매핑합니다.

---

## ✅ 테스트

```bash
./gradlew :safety-settings:test
```

- `SafeChatServiceTests`: 가짜 `ChatModel`로 정상/`SAFETY` 차단/프롬프트 차단 판정 및 요청 단위 SafetySettings 전달 검증
- `SafetyControllerTests`: MockMvc로 차단 시 400 `ProblemDetail` 변환 검증
- `SafetySettingsApplicationTests`: `application.yaml` 전역 safety-settings 바인딩 검증
- `SafetySettingsIntegrationTests`: `SPRING_AI_GOOGLE_GENAI_API_KEY`가 설정된 경우에만 실제 Gemini 호출
