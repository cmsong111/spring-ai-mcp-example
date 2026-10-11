# Spring AI Observability & Evaluation Example (`observability-evaluation`)

Spring AI의 **Micrometer 관측성(메트릭·분산 추적)** 과 **LLM-as-a-Judge 평가기(`RelevancyEvaluator`, `FactCheckingEvaluator`)** 를 결합하여, 프로덕션에서 가장 중요한 두 질문인 _"비용이 얼마나 나가는가?"_ 와 _"답변 품질이 일정한가?"_ 를 측정하는 예제 프로젝트입니다.

> 📝 대응 블로그 포스트: **포스트 17 — Spring AI Micrometer 메트릭 연동과 RelevancyEvaluator 기반 응답 품질 검증**

## 📌 주요 특징

- **자동 계측 메트릭**: ChatModel/ChatClient 호출 시 Spring AI가 아래 메트릭을 자동 기록하며 `/actuator/prometheus`로 노출
  - `gen_ai.client.token.usage` — 입력/출력/전체 토큰 사용량 카운터 (`gen_ai.token.type` = `input` / `output` / `total`)
  - `gen_ai.client.operation` — 모델 호출 지연 시간 타이머
  - `spring.ai.chat.client` — ChatClient 호출(어드바이저 포함) 지연 시간 타이머
- **분산 추적**: Micrometer Tracing(Brave) + Zipkin으로 `HTTP 요청 → ChatClient → Advisor → ChatModel` 스팬 추적, 로그에 `traceId/spanId` 포함
- **프롬프트/응답 로깅**: `spring.ai.chat.client.observations.log-prompt` 등 관측 프로퍼티로 내용 로깅 (운영에서는 민감정보 주의)
- **품질 평가**: `RelevancyEvaluator`(답변이 검색 문맥에 부합하는가), `FactCheckingEvaluator`(주장이 문서로 뒷받침되는가)
- **평가 결과 메트릭**: 평가 통과/실패를 `ai.evaluation.result` 카운터로 기록해 Grafana에서 통과율 추적
- **로컬 관측 스택**: `compose.yaml`로 Zipkin(9411) · Prometheus(9090) · Grafana(3000)를 `bootRun` 시 자동 기동 (`spring-boot-docker-compose`)

```mermaid
flowchart LR
    U[Client] -->|POST /api/ask| A[AssistantService]
    A -->|retrieve| K[KnowledgeBase]
    A -->|ChatClient.call| G[Gemini]
    U -->|POST /api/evaluate/*| E[EvaluationService]
    E --> A
    E -->|Judge 호출| G
    A & E -. Observation .-> M[Micrometer]
    M -->|/actuator/prometheus| P[Prometheus] --> GF[Grafana]
    M -->|spans| Z[Zipkin]
```

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행 (Docker 필요)
```bash
./gradlew :observability-evaluation:bootRun
```
- 애플리케이션: `http://localhost:8096`
- Zipkin: `http://localhost:9411`
- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3000` (익명 Admin 접속, Prometheus/Zipkin 데이터소스 자동 등록)

> Docker 없이 실행하려면 `--spring.docker.compose.enabled=false --management.tracing.export.enabled=false`를 붙이세요.

---

## 📡 API 사용 예시

### ① RAG 질의응답 (메트릭·트레이스 생성)
```bash
curl -s -X POST http://localhost:8096/api/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "미사용 연차는 며칠까지 이월할 수 있나요?"}'
```

### ② Relevancy 평가 (답변 생성 → 심사 모델이 YES/NO 판정)
```bash
curl -s -X POST http://localhost:8096/api/evaluate/relevancy \
  -H "Content-Type: application/json" \
  -d '{"question": "재택근무는 주 몇 회까지 신청할 수 있나요?"}'
```
**응답 예시:**
```json
{
  "evaluator": "relevancy",
  "target": "재택근무는 주 몇 회까지 신청할 수 있나요?",
  "answer": "재택근무는 주 2회까지 신청할 수 있으며, 팀장 승인 후 전자결재로 확정됩니다.",
  "pass": true,
  "score": 1.0,
  "sourceDocumentIds": ["policy-remote-work"]
}
```

### ③ Fact Checking 평가
```bash
curl -s -X POST http://localhost:8096/api/evaluate/fact-check \
  -H "Content-Type: application/json" \
  -d '{"claim": "직무 관련 외부 교육비는 연간 500만 원까지 지원한다."}'
# → "pass": false (문서에는 200만 원 한도)
```

### ④ 메트릭 확인
```bash
curl -s http://localhost:8096/actuator/prometheus | grep -E "gen_ai_client|spring_ai_chat_client|ai_evaluation"
```
**출력 예시:**
```text
gen_ai_client_token_usage_total{gen_ai_operation_name="chat",gen_ai_request_model="gemini-3.5-flash-lite",gen_ai_system="google_genai",gen_ai_token_type="input",...} 412.0
gen_ai_client_token_usage_total{...,gen_ai_token_type="output",...} 58.0
gen_ai_client_operation_seconds_count{...} 3
ai_evaluation_result_total{evaluator="relevancy",pass="true",...} 1.0
```

### Grafana에서 사용할 PromQL 예시
```promql
# 분당 토큰 사용량 (입력/출력)
sum by (gen_ai_token_type) (rate(gen_ai_client_token_usage_total[1m])) * 60

# 모델 호출 p95 지연 시간
histogram_quantile(0.95, sum by (le) (rate(gen_ai_client_operation_seconds_bucket[5m])))

# 평가 통과율
sum(ai_evaluation_result_total{pass="true"}) / sum(ai_evaluation_result_total)
```

---

## 🧪 테스트

```bash
# 단위 테스트 (API 키 불필요, 답변 모델·심사 모델 Mock)
./gradlew :observability-evaluation:test

# 실제 Gemini 호출 품질 회귀 테스트 (API 키가 있을 때만 실행)
SPRING_AI_GOOGLE_GENAI_API_KEY=... ./gradlew :observability-evaluation:test --tests "*IntegrationTests"
```

통합 테스트는 다음을 검증합니다.
- 모델 호출 후 `gen_ai.client.token.usage`, `gen_ai.client.operation` 메트릭이 기록되는가
- 문맥에 근거한 답변이 `RelevancyEvaluator`를 통과하는가
- 문서와 일치하는 주장은 통과, 틀린 주장은 `FactCheckingEvaluator`에서 실패하는가

### GitHub Actions로 품질 회귀 테스트 자동화 (예시)

`.github/workflows/ai-quality.yml`로 저장하고, 저장소 Settings → Secrets에 `SPRING_AI_GOOGLE_GENAI_API_KEY`를 등록합니다.

```yaml
name: AI Quality Regression

on:
  pull_request:
    paths:
      - 'observability-evaluation/**'
  workflow_dispatch:

jobs:
  evaluate:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '25'

      - uses: gradle/actions/setup-gradle@v4

      - name: Run evaluation tests
        env:
          SPRING_AI_GOOGLE_GENAI_API_KEY: ${{ secrets.SPRING_AI_GOOGLE_GENAI_API_KEY }}
        run: ./gradlew :observability-evaluation:test --tests "*IntegrationTests"

      - name: Upload test report
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: evaluation-report
          path: observability-evaluation/build/reports/tests/test
```

> 💡 시크릿이 없는 포크 PR에서는 `@EnabledIfEnvironmentVariable` 때문에 통합 테스트가 자동으로 건너뛰어집니다.

---

## ⚠️ 참고 사항

- Spring AI 기본 평가기는 심사 모델의 응답이 정확히 `yes`일 때만 통과(점수 1.0)로 판정합니다. 심사 모델이 `YES.`처럼 부가 문자를 붙이면 실패로 처리될 수 있으므로, 필요하면 `RelevancyEvaluator.builder().promptTemplate(...)`로 프롬프트를 조정하세요.
- 심사(Judge) 모델은 답변 생성 모델과 같은 모델을 쓰고 있습니다. 실무에서는 더 상위 모델을 심사용으로 분리하는 것을 권장합니다.
- `log-prompt` / `log-completion`은 사용자 입력과 모델 응답을 그대로 로그에 남깁니다. 운영 환경에서는 `false`로 두세요.
- `KnowledgeBase`는 관측·평가에 집중하기 위한 단순 키워드 검색입니다. 실제 벡터 검색은 `rag-pgvector` 모듈(포스트 15)을 참고하세요.

## 🗂 핵심 클래스

| 클래스 | 역할 |
| :--- | :--- |
| `AssistantService` | 문서 검색 + 문맥 주입 + ChatClient 호출 (자동 계측 대상) |
| `EvaluationService` | `RelevancyEvaluator` / `FactCheckingEvaluator` 실행 및 `ai.evaluation.result` 메트릭 기록 |
| `KnowledgeBase` | 예제용 인메모리 사내 규정 문서 |
| `compose.yaml`, `docker/` | Zipkin · Prometheus · Grafana 로컬 관측 스택 |
