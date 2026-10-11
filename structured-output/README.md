# Spring AI Structured Output Example (`structured-output`)

Spring AI의 `BeanOutputConverter`와 Gemini Provider-Native JSON Schema를 활용하여 LLM 응답을 Kotlin DTO로 안전하게 매핑하는 예제 프로젝트입니다.

> 📝 대응 포스트: **포스트 5. Spring AI BeanOutputConverter와 Gemini Provider-Native JSON Schema를 활용한 구조화된 출력**

## 📌 주요 특징

- **`BeanOutputConverter` 원리 확인**: DTO 클래스로부터 생성되는 포맷 지시문과 JSON Schema를 엔드포인트로 직접 확인
- **`.entity()` 한 줄 매핑**: 평면 DTO, 중첩 객체 + `List` + `Enum` 계층형 DTO 매핑
- **제네릭 컬렉션 매핑**: `ParameterizedTypeReference<List<CuratedBook>>`로 리스트 반환
- **Provider-Native JSON Schema**: `.entity(Type::class.java) { it.useProviderStructuredOutput() }`로 스키마를 프롬프트 대신 Gemini `responseJsonSchema`로 전달
- **Gemini 옵션 직접 지정**: `GoogleGenAiChatOptions.responseMimeType` / `responseSchema`를 명시적으로 설정하는 방식 비교

### 프롬프트 기반 vs Provider-Native 비교

| 구분 | 프롬프트 기반 (기본값) | Provider-Native |
| :--- | :--- | :--- |
| 사용법 | `.entity(ReadingCuration::class.java)` | `.entity(ReadingCuration::class.java) { it.useProviderStructuredOutput() }` |
| 스키마 전달 위치 | 사용자 메시지 끝에 포맷 지시문 덧붙임 | `GoogleGenAiChatOptions.outputSchema` → Gemini `responseMimeType=application/json` + `responseJsonSchema` |
| 강제 수준 | 모델이 지시를 "따르도록" 요청 | 모델 디코딩 단계에서 스키마 강제 (Constrained Decoding) |

> Kotlin data class 역직렬화를 위해 `tools.jackson.module:jackson-module-kotlin`(Jackson 3)을 추가했습니다. `BeanOutputConverter`가 ServiceLoader로 자동 감지합니다.

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행
```bash
./gradlew :structured-output:bootRun
```
애플리케이션은 기본 포트 `8084`에서 실행됩니다.

---

## 🧪 API 예시

```bash
# 1. BeanOutputConverter가 생성한 포맷 지시문 / JSON Schema 확인
curl "http://localhost:8084/api/structured/schema"

# 2. 평면 DTO 매핑
curl -G "http://localhost:8084/api/structured/book" --data-urlencode "topic=스프링부트"

# 3. 중첩 객체 + Enum 매핑 (프롬프트 기반)
curl -G "http://localhost:8084/api/structured/curation" --data-urlencode "theme=객체지향 설계"

# 4. 중첩 객체 + Enum 매핑 (Provider-Native JSON Schema)
curl -G "http://localhost:8084/api/structured/curation/native" --data-urlencode "theme=객체지향 설계"

# 5. Gemini responseMimeType / responseSchema 직접 지정
curl -G "http://localhost:8084/api/structured/curation/gemini-options" --data-urlencode "theme=객체지향 설계"

# 6. 제네릭 리스트 매핑
curl -G "http://localhost:8084/api/structured/books" --data-urlencode "topic=데이터베이스" -d "count=3"
```

응답 예시 (`/curation/native`):
```json
{
  "theme": "객체지향 설계",
  "targetLevel": "INTERMEDIATE",
  "books": [
    {
      "title": "Clean Code",
      "author": "Robert C. Martin",
      "publishedYear": 2008,
      "level": "BEGINNER",
      "category": "PROGRAMMING",
      "keyTakeaways": ["의미 있는 이름", "작은 함수", "주석보다 코드"]
    }
  ],
  "curatorComment": "코드 품질에서 시작해 도메인 모델링으로 확장합니다."
}
```

---

## ✅ 테스트

```bash
./gradlew :structured-output:test
```

- `BeanOutputConverterTests`: JSON Schema 생성(Enum/required/description), 중첩·Enum·마크다운 코드블록·제네릭 리스트 역직렬화 검증
- `StructuredOutputServiceTests`: 가짜 `ChatModel`로 최종 요청을 캡처해 프롬프트 기반(포맷 지시문 추가) vs 네이티브(`responseSchema` 설정) 차이 검증
- `StructuredOutputIntegrationTests`: `SPRING_AI_GOOGLE_GENAI_API_KEY`가 설정된 경우에만 실제 Gemini 호출
