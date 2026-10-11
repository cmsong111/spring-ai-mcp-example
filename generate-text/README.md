# Spring AI ChatClient Text Generation Example (`generate-text`)

Spring AI의 `ChatClient`를 활용한 기본적인 텍스트 생성 및 구조화된 출력(Structured Output) 예제입니다.

> 📝 대응 포스트: **포스트 2. Spring AI Google GenAI ChatClient Fluent API 기본 구성과 동기 호출**

## 📌 주요 특징

- **`ChatClient` Fluent API 사용**: 최신 Spring AI 권장 방식으로 프롬프트 구성 및 LLM 호출
- **단순 텍스트 질의**: 사용자 질문에 대한 응답 반환
- **시스템 프롬프트 (페르소나 지정)**: AI 어시스턴트의 역할 및 톤앤매너 제어
- **기본 모델 파라미터 (`GoogleGenAiChatOptions`)**: `ChatClient.Builder.defaultOptions()`로 temperature, maxOutputTokens를 전역 지정
- **요청 단위 모델 스위칭**: 고속 응답용 경량 모델(`FAST`)과 Thinking을 켠 추론 모델(`REASONING`)을 요청마다 선택
- **Mockito 단위 테스트**: `ChatModel`만 mock으로 대체하고 실제 `ChatClient`를 구성해 Prompt·옵션 전달을 검증 (API 키 불필요)
- **구조화된 출력 (Structured Output)**: LLM의 응답을 DTO (`BookRecommendation`) 객체로 직접 매핑/역직렬화

---

## 🚀 실행 방법

### 1. 환경 변수 설정
Google Gemini API 키를 환경 변수로 설정합니다:
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행
```bash
./gradlew :generate-text:bootRun
```
애플리케이션은 기본 포트 `8081`에서 실행됩니다.

---

## ⚙️ 설정 (`application.yaml`)

```yaml
spring:
  ai:
    google:
      genai:
        api-key: ${SPRING_AI_GOOGLE_GENAI_API_KEY:demo-key}
        chat:
          model: gemini-3.5-flash-lite
          temperature: 0.7
          max-output-tokens: 2048

app:
  models:
    fast: gemini-3.5-flash-lite
    reasoning: gemini-3.5-flash
```

> ⚠️ Spring AI 2.0.1부터 `spring.ai.google.genai.chat.options.*` 경로는 deprecated이며 `spring.ai.google.genai.chat.*`로 바뀌었습니다.

옵션 우선순위는 `application.yaml` < `ChatClient.Builder.defaultOptions()` < 요청의 `.options()` 순서이며, 같은 항목은 뒤쪽이 덮어씁니다.

---

## 📡 API 엔드포인트 및 호출 예시

### 1. 단순 텍스트 생성
- **URL**: `GET /api/generate?prompt={질문}`
- **Curl 예시**:
```bash
curl -G "http://localhost:8081/api/generate" --data-urlencode "prompt=Spring AI란 무엇인가요?"
```
- **응답 예시**:
```json
{
  "result": "Spring AI는 스프링 생태계에서 인공지능(AI) 애플리케이션 개발을 돕는..."
}
```

### 2. 시스템 프롬프트(페르소나) 지정 텍스트 생성
- **URL**: `POST /api/generate/custom`
- **Curl 예시**:
```bash
curl -X POST "http://localhost:8081/api/generate/custom" \
  -H "Content-Type: application/json" \
  -d '{
    "systemPrompt": "5살 아이에게 눈높이를 맞추어 귀엽고 쉽게 설명해줘.",
    "prompt": "양자컴퓨터가 뭐야?"
  }'
```

### 3. 요청 단위 모델 스위칭
- **URL**: `GET /api/generate/model?tier={FAST|REASONING}&prompt={질문}`
- **Curl 예시**:
```bash
curl -G "http://localhost:8081/api/generate/model" \
  --data-urlencode "tier=REASONING" \
  --data-urlencode "prompt=1부터 100까지 소수의 합은?"
```
- **응답 예시**:
```json
{
  "tier": "REASONING",
  "model": "gemini-3.5-flash",
  "result": "1부터 100까지 소수의 합은 1060입니다...",
  "elapsedMillis": 4210
}
```

### 4. 구조화된 출력 (DTO 매핑)
- **URL**: `GET /api/generate/book?topic={주제}`
- **Curl 예시**:
```bash
curl -G "http://localhost:8081/api/generate/book" --data-urlencode "topic=클린 아키텍처"
```
- **응답 예시**:
```json
{
  "title": "클린 아키텍처: 소프트웨어 구조와 설계의 원칙",
  "author": "로버트 C. 마틴",
  "genre": "소프트웨어 공학",
  "summary": "유지보수가 쉽고 유연한 시스템을 구축하기 위한 핵심 아키텍처 설계 지침서입니다.",
  "reasonsToRead": [
    "비즈니스 로직과 외부 프레임워크를 분리하는 법을 배울 수 있습니다.",
    "테스트 용이성을 극대화하는 설계를 이해할 수 있습니다."
  ]
}
```

---

## 🧪 테스트

```bash
# 단위 테스트 (API 키 불필요)
./gradlew :generate-text:test

# 실제 Gemini 호출 통합 테스트 (환경 변수가 있을 때만 실행)
SPRING_AI_GOOGLE_GENAI_API_KEY="..." ./gradlew :generate-text:test
```

| 테스트 | 내용 |
| :--- | :--- |
| `TextGenerationServiceTests` | mock `ChatModel`로 시스템/유저 메시지, defaultOptions 병합, 모델 스위칭 옵션 검증 |
| `TextGenerationIntegrationTests` | 실제 Gemini 호출 (단순 생성, 구조화된 출력) |
