# Spring AI ETL Pipeline & Document Chunking Example (`rag-etl`)

Spring AI의 `DocumentReader` ➔ `TokenTextSplitter` ➔ 메타데이터 인리치먼트로 이어지는 ETL 파이프라인을 구성하여, 사내 문서(PDF, Markdown, Text)를 RAG에 적합한 청크로 분할하는 예제 프로젝트입니다.

> 📝 블로그 포스트 14: **Spring AI ETL 파이프라인과 TokenTextSplitter를 활용한 사내 문서 청킹**

## 📌 주요 특징

- **Extract (`DocumentReader`)**: 확장자별 Reader 자동 선택
  - `PagePdfDocumentReader`: PDF를 페이지 단위 Document로 추출 (`page_number`, `file_name` 메타데이터 자동 기록)
  - `MarkdownDocumentReader`: 헤더/문단/코드블록/인용문 단위 추출 (`title`, `category` 메타데이터)
  - `TextReader`: 일반 텍스트
- **Transform (`TokenTextSplitter`)**: 토큰 수 기준 청킹 (`chunkSize`, `minChunkSizeChars`, `minChunkLengthToEmbed`, `maxNumChunks`, `keepSeparator`)
  - 분할된 청크에는 `parent_document_id`, `chunk_index`, `total_chunks`가 자동으로 추가되고 원본 메타데이터가 그대로 복사됩니다.
- **Chunk Overlap (`ChunkOverlapTransformer`)**: Spring AI 2.0.1의 `TokenTextSplitter`는 오버랩 옵션이 없으므로, 이전 청크의 마지막 문장을 토큰 한도 내에서 다음 청크 앞에 덧붙이는 커스텀 `DocumentTransformer`를 제공합니다. (문장 단위로 붙이므로 한글이 토큰 경계에서 깨지지 않음)
- **Metadata Enrichment**
  - `SourceMetadataEnricher`: `department`, `author`, `source_type`, `ingested_at` 주입 (벡터 검색 시 필터/권한 체크용)
  - `KeywordMetadataEnricher` (선택): Gemini로 청크별 키워드 5개를 추출해 `excerpt_keywords`에 저장

```mermaid
flowchart LR
    File["📄 PDF / MD / TXT"] --> Reader["DocumentReader<br/>(Extract)"]
    Reader --> Splitter["TokenTextSplitter"]
    Splitter --> Overlap["ChunkOverlapTransformer"]
    Overlap --> Source["SourceMetadataEnricher"]
    Source -.선택.-> Keyword["KeywordMetadataEnricher<br/>(Gemini)"]
    Source --> Chunks["청크 목록 JSON"]
    Keyword --> Chunks
```

---

## 🚀 실행 방법

### 1. 환경 변수 설정
키워드 추출(`enrichKeywords=true`)을 사용할 때만 필요합니다.
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행
```bash
./gradlew :rag-etl:bootRun
```
애플리케이션은 기본 포트 `8093`에서 실행됩니다.

---

## 🧪 API 예시

### PDF 청킹 (300토큰, 50토큰 오버랩, 부서 메타데이터)
```bash
curl -F "file=@handbook.pdf" \
  "http://localhost:8093/api/etl/chunks?chunkSize=300&overlapTokens=50&department=HR&author=김남주"
```

### Markdown 청킹 + Gemini 키워드 추출
```bash
curl -F "file=@rag-etl/src/test/resources/docs/employee-handbook.md" \
  "http://localhost:8093/api/etl/chunks?department=HR&enrichKeywords=true"
```

### 응답 예시
```json
{
  "fileName": "handbook.pdf",
  "sourceDocuments": 3,
  "totalChunks": 7,
  "chunks": [
    {
      "id": "6f0c...",
      "tokenCount": 287,
      "text": "Page 1 rule 1: employees must follow ...",
      "metadata": {
        "author": "김남주",
        "chunk_index": 0,
        "department": "HR",
        "file_name": "handbook.pdf",
        "ingested_at": "2026-10-11T03:00:00Z",
        "page_number": 1,
        "parent_document_id": "a1b2...",
        "source_type": "pdf",
        "total_chunks": 3
      }
    }
  ]
}
```

| 파라미터 | 기본값 | 설명 |
| :--- | :---: | :--- |
| `chunkSize` | `800` | 청크당 목표 토큰 수 |
| `overlapTokens` | `0` | 이전 청크에서 가져올 최대 오버랩 토큰 수 |
| `minChunkSizeChars` | `350` | 문장부호에서 자를 때 보장할 최소 글자 수 |
| `department`, `author` | - | 필터링용 메타데이터 |
| `enrichKeywords` | `false` | Gemini 키워드 추출 여부 |

> ℹ️ 토큰 수는 `TokenTextSplitter`와 동일한 `CL100K_BASE` 인코딩 기준이며, Gemini의 실제 토크나이저와는 차이가 있습니다. 임베딩 모델 입력 한도에 대한 근사치로 사용하세요.

---

## ✅ 테스트

```bash
./gradlew :rag-etl:test
```

- `EtlServiceTests`: PDFBox로 테스트용 PDF를 생성하여 페이지/청크 분할, 메타데이터 보존, 오버랩, Markdown 한글 처리 검증 (API 키 불필요)
- `KeywordEnrichmentIntegrationTests`: `SPRING_AI_GOOGLE_GENAI_API_KEY`가 설정된 경우에만 Gemini 키워드 추출 검증
