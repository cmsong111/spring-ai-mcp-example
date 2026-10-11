# Spring AI PGvector & Google GenAI Embeddings RAG Example (`rag-pgvector`)

PostgreSQL `pgvector`와 Google GenAI 임베딩(`gemini-embedding-001`)으로 사내 문서를 벡터화하고, `QuestionAnswerAdvisor`로 검색 결과를 프롬프트에 자동 주입하여 출처와 함께 답변하는 RAG 예제 프로젝트입니다.

> 📝 블로그 포스트 15: **PostgreSQL PGvector와 Google GenAI Embeddings 기반 RAG 질의응답**

## 📌 주요 특징

- **pgvector 자동 구성**: `spring-ai-starter-vector-store-pgvector`가 `vector_store` 테이블과 HNSW(`vector_cosine_ops`) 인덱스를 자동 생성
- **Google GenAI Text Embedding**: `gemini-embedding-001` 모델을 768차원으로 축소(`dimensions: 768`)하여 사용
- **Docker Compose 연동**: `spring-boot-docker-compose`가 `bootRun` 시 `pgvector/pgvector:pg17` 컨테이너를 자동 기동하고 DataSource를 연결
- **유사도 검색**: `topK`, `similarityThreshold`, 메타데이터 `filterExpression` (예: `department == 'HR' && year >= 2026`)
- **`QuestionAnswerAdvisor`**: 검색된 청크를 한국어 프롬프트 템플릿에 주입하고, 응답 메타데이터(`qa_retrieved_documents`)에서 출처 문서를 추출

```mermaid
sequenceDiagram
    participant U as Client
    participant S as RagService
    participant A as QuestionAnswerAdvisor
    participant V as PgVectorStore
    participant E as Gemini Embedding
    participant G as Gemini Chat
    U->>S: POST /api/rag/ask
    S->>A: chatClient.prompt().advisors(qa)
    A->>E: 질문 임베딩 (768차원)
    A->>V: 코사인 유사도 검색 (topK, threshold, filter)
    V-->>A: 관련 청크
    A->>G: 질문 + 참고 정보 프롬프트
    G-->>S: 답변 + qa_retrieved_documents
    S-->>U: answer + sources
```

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행 (Docker 필요)
```bash
./gradlew :rag-pgvector:bootRun
```
- `rag-pgvector/compose.yaml`의 pgvector 컨테이너가 자동으로 기동됩니다. (`lifecycle-management: start-only`로 앱 종료 후에도 데이터 유지)
- 컨테이너 정리: `docker compose -f rag-pgvector/compose.yaml down`
- 애플리케이션은 기본 포트 `8094`에서 실행됩니다.

---

## 🧪 API 예시

### 1. 샘플 사내 규정 문서 적재
```bash
curl -X POST http://localhost:8094/api/rag/documents/sample
```

### 2. 직접 문서 적재
```bash
curl -X POST http://localhost:8094/api/rag/documents \
  -H "Content-Type: application/json" \
  -d '[{"text": "사내 동호회 활동비는 1인당 월 3만 원까지 지원됩니다.", "metadata": {"department": "HR", "year": 2026}}]'
```

### 3. 유사도 검색 (LLM 호출 없음)
```bash
curl -G http://localhost:8094/api/rag/search \
  --data-urlencode "query=비밀번호 변경 주기" \
  --data-urlencode "topK=3" \
  --data-urlencode "similarityThreshold=0.5" \
  --data-urlencode "filterExpression=department == 'SECURITY'"
```

### 4. RAG 질의응답
```bash
curl -X POST http://localhost:8094/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "남은 연차는 내년으로 이월할 수 있나요?", "filterExpression": "department == '\''HR'\''"}'
```
```json
{
  "answer": "아니요, 미사용 연차는 다음 해로 이월되지 않습니다.",
  "sources": [
    { "id": "...", "score": 0.82, "text": "미사용 연차는 다음 해로 이월되지 않습니다. ...", "metadata": { "department": "HR", "file_name": "employee-handbook.pdf" } }
  ]
}
```

### 5. 메타데이터 필터로 삭제 (문서 재색인 시)
```bash
curl -G -X DELETE http://localhost:8094/api/rag/documents \
  --data-urlencode "filterExpression=file_name == 'expense-policy.pdf'"
```

### 6. pgvector 스키마 확인
```bash
docker compose -f rag-pgvector/compose.yaml exec pgvector psql -U rag -d rag \
  -c "\d vector_store" -c "SELECT indexdef FROM pg_indexes WHERE tablename = 'vector_store';"
```

---

## ⚙️ 핵심 설정 (`application.yaml`)

```yaml
spring:
  ai:
    google:
      genai:
        api-key: ${SPRING_AI_GOOGLE_GENAI_API_KEY}
        embedding:
          api-key: ${SPRING_AI_GOOGLE_GENAI_API_KEY}   # 임베딩은 별도 연결 설정 사용
          text:
            model: gemini-embedding-001
            dimensions: 768
    vectorstore:
      pgvector:
        initialize-schema: true
        index-type: hnsw
        distance-type: cosine-distance
        dimensions: 768
```

> ⚠️ **임베딩 API 키**: Google GenAI 임베딩 자동 구성은 `spring.ai.google.genai.embedding.api-key`를 별도로 읽습니다. 챗 모델의 `spring.ai.google.genai.api-key`만 설정하면 임베딩 호출이 실패합니다.
>
> ⚠️ **차원 수**: `gemini-embedding-001`의 기본 출력은 3072차원이지만 pgvector HNSW 인덱스는 최대 2000차원까지만 지원하므로 768로 축소합니다. 임베딩 모델과 벡터 스토어의 `dimensions`는 반드시 같아야 하며, 변경 시 테이블을 다시 만들어야 합니다.

---

## ✅ 테스트

```bash
./gradlew :rag-pgvector:test
```

| 테스트 | 필요 조건 | 내용 |
| :--- | :--- | :--- |
| `RagServiceTests` | 없음 | 가짜 ChatModel + mock VectorStore로 SearchRequest 전달, QuestionAnswerAdvisor 프롬프트 주입·출처 반환 검증 |
| `PgVectorStoreContainerTests` | Docker | Testcontainers pgvector에서 `vector(768)` 컬럼, HNSW 인덱스, 필터 검색·삭제 검증 (가짜 임베딩 모델 사용) |
| `RagPgvectorIntegrationTests` | Docker + API 키 | 실제 Gemini 임베딩·챗으로 End-to-End RAG 검증 |
