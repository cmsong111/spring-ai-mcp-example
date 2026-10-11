# Spring AI Tool Calling Example (`tool-calling`)

`@Tool` 어노테이션으로 스프링 빈 메서드를 Gemini가 직접 호출할 수 있는 도구(Function Calling)로 노출하고, 주문 배송 조회·날씨 조회 같은 실시간 데이터를 답변에 활용하는 예제 프로젝트입니다.

> 📝 블로그 포스트 9: **@Tool 어노테이션 기반 Function Calling(도구 호출)과 외부 API 연동**

## 📌 주요 특징

- **선언적 도구 정의**: `@Tool(description)`과 `@ToolParam(description)`이 JSON Schema로 변환되어 Gemini에게 전달됩니다.
- **`.tools(...)` 바인딩**: 요청 단위로 `OrderTools`, `WeatherTools` 빈을 도구로 바인딩합니다.
- **도구 호출 흐름**: Gemini의 Function Call 요청 → `ToolCallingAdvisor`가 `@Tool` 메서드 실행 → 결과를 Gemini에 재전달 → 최종 자연어 답변
- **입력 검증과 예외 처리**: 도구 안에서 `require()`로 입력을 검증하고, 예외는 `ToolExecutionException`으로 감싸진 뒤 `ToolExecutionExceptionProcessor`가 **에러 메시지를 도구 결과로 모델에게 돌려줍니다**. 모델은 이를 근거로 사용자에게 정중하게 안내합니다.
  - ⚠️ 기본 `DefaultToolExecutionExceptionProcessor`는 에러 메시지를 일반 문자열로 반환하는데, Spring AI 2.0.1의 `GoogleGenAiChatModel`은 도구 결과를 JSON으로 파싱하므로 `Failed to parse JSON` 예외가 발생합니다. 이 예제는 `{"error": "..."}` JSON으로 감싸는 커스텀 처리기 빈을 등록합니다(`ToolCallingApplication.toolExecutionExceptionProcessor`).
- **호출 횟수 안전장치**: `spring.ai.tools.limits.*`로 한 턴 안의 도구 호출 횟수를 제한합니다.

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행
```bash
./gradlew :tool-calling:bootRun
```
애플리케이션은 기본 포트 `8088`에서 실행됩니다.

---

## 📡 API 명세 및 Curl 호출 예시

### 도구 호출 대화
- **URL**: `POST /api/tools/chat`
```bash
curl -X POST http://localhost:8088/api/tools/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "주문번호 ORD-1002 배송 상태 알려줘"}'
```
```json
{ "answer": "주문하신 27인치 모니터(ORD-1002)는 현재 한진택배로 배송 중이며, 운송장 번호는 4021-5678-0002입니다. 도착 예정일은 2026년 10월 13일입니다." }
```

서버 콘솔에는 Gemini가 요청한 도구 호출 로그가 남습니다.
```
INFO  ... OrderTools : [Tool] getOrderStatus(orderId=ORD-1002)
```

### 비교: 도구 없이 대화
- **URL**: `POST /api/tools/chat/no-tools`
```bash
curl -X POST http://localhost:8088/api/tools/chat/no-tools \
  -H "Content-Type: application/json" \
  -d '{"message": "주문번호 ORD-1002 배송 상태 알려줘"}'
```
도구가 없으면 모델은 실시간 주문 데이터에 접근할 수 없어 "확인할 수 없다"는 답변을 하게 됩니다.

### 예제 주문 데이터
- **URL**: `GET /api/orders`

| 주문번호 | 고객 | 상품 | 상태 |
| :--- | :--- | :--- | :--- |
| ORD-1001 | 김남주 | 기계식 키보드 | DELIVERED |
| ORD-1002 | 김남주 | 27인치 모니터 | SHIPPED |
| ORD-1003 | 이영희 | 무선 마우스 | PREPARING |
| ORD-1004 | 박철수 | USB-C 허브 | CANCELLED |

---

## ⚙️ 도구 예외 처리 설정

```yaml
spring:
  ai:
    tools:
      throw-exception-on-error: false   # 예외 메시지를 모델에게 돌려줌 (true면 애플리케이션으로 예외 전파)
      limits:
        max-calls-per-tool-default: 5   # 도구별 최대 호출 횟수 (한 턴 기준)
        max-total-tool-calls: 10        # 전체 도구 호출 횟수
        on-limit-exceeded: return-error-response
```

| 상황 | 동작 |
| :--- | :--- |
| `getOrderStatus("1002")` (형식 오류) | `IllegalArgumentException` → "주문번호 형식이 올바르지 않습니다..." 메시지가 모델에게 전달 |
| `getOrderStatus("ORD-9999")` (없는 주문) | `OrderNotFoundException` → "주문을 찾을 수 없습니다" 메시지가 모델에게 전달 |
| 체크 예외(IOException 등) | 설정과 무관하게 `ToolExecutionException`이 애플리케이션으로 전파 |

---

## 🧪 테스트

```bash
./gradlew :tool-calling:test
```

| 테스트 | 내용 |
| :--- | :--- |
| `OrderToolsTests` | 도구 메서드 직접 호출, `ToolCallbacks.from()`으로 생성된 JSON Schema, 예외 → 모델용 메시지 변환 검증 (API 키 불필요) |
| `ToolCallingIntegrationTests` | 실제 Gemini가 도구를 호출해 운송장 번호/날씨를 답변하는지 검증 (`SPRING_AI_GOOGLE_GENAI_API_KEY` 필요) |
