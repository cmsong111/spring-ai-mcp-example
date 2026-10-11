# Spring AI Google GenAI Image Generation Example (`image-generation`)

Spring AI의 Google GenAI `ImageModel`로 이미지를 생성하고, 생성된 이미지를 저장소에 보관한 뒤 메타데이터를 DB에 기록하는 파이프라인 예제입니다.
이미지 생성은 시간이 오래 걸리므로 `@Async` + `@TransactionalEventListener`로 요청 스레드와 분리했습니다.

> 📝 대응 포스트: **포스트 6. Google GenAI ImageModel을 활용한 이미지 생성 및 스토리지 저장 파이프라인**

## 📌 주요 특징

- **`spring-ai-starter-model-google-genai-image`**: Gemini 네이티브 이미지 생성 모델(`gemini-2.5-flash-image`)을 `ImageModel` 인터페이스로 호출
- **`GoogleGenAiImageOptions`**: 가로세로 비율(`aspectRatio`), 해상도(`imageSize`), 사람 생성 정책(`personGeneration`, Vertex AI 모드 전용)을 요청마다 지정
- **저장소 추상화 (`ImageStorage`)**: 기본은 로컬 파일 시스템(`./generated-images/yyyy-MM-dd/{jobId}.png`). 같은 인터페이스로 S3 구현을 끼워 넣을 수 있음
- **비동기 작업 파이프라인**: 작업 접수(PENDING) → 별도 스레드 풀에서 생성(RUNNING) → 저장 후 COMPLETED/FAILED 기록 (H2 + JPA)
- **거절 응답 처리**: 모델이 이미지 대신 텍스트(거절 사유 등)만 반환하면 `422`로 사유를 응답

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

> 이미지 생성 모델은 무료 티어에서 제공되지 않을 수 있습니다. 결제 계정이 연결된 API 키를 사용하세요.

### 2. 애플리케이션 실행
```bash
./gradlew :image-generation:bootRun
```
애플리케이션은 기본 포트 `8085`에서 실행됩니다.

---

## 🧪 API 예시

### 동기 생성 (이미지 바이너리를 바로 응답)
```bash
curl -X POST http://localhost:8085/api/images/generate \
  -H "Content-Type: application/json" \
  -d '{"prompt": "노을 지는 한강 위를 나는 고양이, 수채화 스타일", "aspectRatio": "16:9"}' \
  --output cat.png
```

### 비동기 생성 작업
```bash
# 1) 작업 접수 → 202 Accepted + jobId
curl -X POST http://localhost:8085/api/images/jobs \
  -H "Content-Type: application/json" \
  -d '{"prompt": "개발자 블로그 썸네일, 미니멀한 플랫 일러스트", "aspectRatio": "16:9"}'

# 2) 상태 조회 (PENDING → RUNNING → COMPLETED)
curl http://localhost:8085/api/images/jobs/{jobId}

# 3) 완료된 이미지 다운로드
curl http://localhost:8085/api/images/jobs/{jobId}/content --output thumbnail.png

# 작업 목록
curl http://localhost:8085/api/images/jobs
```

### 요청 파라미터

| 필드 | 설명 | 예시 |
| :--- | :--- | :--- |
| `prompt` | 생성할 이미지 설명 (필수) | `"파란 하늘 아래 등대"` |
| `aspectRatio` | 가로세로 비율 (기본 `1:1`) | `1:1`, `16:9`, `9:16`, `4:3`, `3:4` |
| `imageSize` | 출력 해상도 (지원 모델에 한함) | `1K`, `2K` |
| `personGeneration` | 사람 생성 정책 (**Vertex AI 모드 전용**) | `DONT_ALLOW`, `ALLOW_ADULT`, `ALLOW_ALL` |

> ⚠️ `personGeneration`은 Vertex AI(Gemini Enterprise Agent Platform) 모드에서만 지원됩니다.
> 이 예제처럼 API 키(Gemini Developer API)로 호출할 때 지정하면
> `personGeneration parameter is only supported in Gemini Enterprise Agent Platform mode` 예외가 발생합니다.

---

## 🗂 구성

```mermaid
flowchart LR
    Client -->|POST /api/images/jobs| Controller
    Controller --> JobService["ImageJobService<br/>(PENDING 저장 + 이벤트 발행)"]
    JobService -.->|커밋 후| Worker["ImageJobWorker<br/>@Async @TransactionalEventListener"]
    Worker --> GenService["ImageGenerationService"] --> ImageModel["GoogleGenAiImageModel"]
    Worker --> Storage["ImageStorage<br/>(LocalFileSystem)"]
    Worker --> DB[("H2: ImageJob")]
```

## ☁️ S3로 저장소 교체하기

`ImageStorage`를 구현한 빈을 등록하고 `LocalFileSystemImageStorage`를 비활성화하면 됩니다. (예: `software.amazon.awssdk:s3` 의존성 추가)

```kotlin
@Component
@Primary
class S3ImageStorage(private val s3: S3Client) : ImageStorage {
    private val bucket = "my-generated-images"

    override fun store(fileName: String, bytes: ByteArray, contentType: String): String {
        val key = "${LocalDate.now()}/$fileName"
        s3.putObject(
            PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build(),
            RequestBody.fromBytes(bytes),
        )
        return key
    }

    override fun load(storageKey: String): ByteArray =
        s3.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(storageKey).build()).asByteArray()
}
```

## ✅ 테스트

```bash
./gradlew :image-generation:test
```

- `ImageGenerationServiceTests`: Fake `ImageModel`로 Base64 디코딩, 옵션 전달, 거절 응답 처리 검증
- `ImageJobFlowTests`: `@MockitoBean ImageModel`로 비동기 작업 접수 → 완료 → 저장소 조회 흐름 검증
- `ImageGenerationIntegrationTests`: `SPRING_AI_GOOGLE_GENAI_API_KEY`가 있을 때만 실제 Gemini 이미지 생성 (`build/test-generated-images/`에 저장)
