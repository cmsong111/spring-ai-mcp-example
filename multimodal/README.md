# Spring AI Gemini Vision & Audio Multimodal Example (`multimodal`)

별도의 OCR 라이브러리나 STT 엔진 없이, Gemini의 네이티브 멀티모달 기능으로 **영수증 이미지**와 **회의 녹음 오디오**를 분석하는 예제입니다.
Spring AI의 `Media` 추상화로 파일을 프롬프트에 첨부하고, Structured Output(`entity()`)으로 결과를 DTO로 받습니다.

> 📝 대응 포스트: **포스트 7. Gemini 비전 및 오디오 멀티모달(Multimodal)을 활용한 영수증 분석과 음성 회의록 요약**

## 📌 주요 특징

- **Spring AI `Media`**: 업로드 바이트와 MIME 타입을 `Media`로 감싸 `UserMessage`에 첨부 (`.user { it.text(...).media(media) }`)
- **비전 + Structured Output**: 영수증 이미지 → `Receipt`(상호명, 결제 일시, 품목, 합계, 통화)
- **오디오 + Structured Output**: 회의 녹음 → `MeetingMinutes`(요약, 참석자, 결정 사항, 액션 아이템)
- **MIME 타입 정규화 (`MediaFile`)**: `audio/mpeg` → `audio/mp3`, `image/jpg` → `image/jpeg` 등 별칭 변환, `octet-stream`일 때 확장자로 추론, 미지원 형식은 `415`로 응답

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 애플리케이션 실행
```bash
./gradlew :multimodal:bootRun
```
애플리케이션은 기본 포트 `8086`에서 실행됩니다.

---

## 🧪 API 예시

### 영수증 분석
```bash
curl -F "file=@receipt.jpg" http://localhost:8086/api/multimodal/receipt
```
```json
{
  "storeName": "SPRING CAFE",
  "purchasedAt": "2026-10-11T09:30:00",
  "items": [
    { "name": "Americano", "quantity": 2, "unitPrice": 4500, "amount": 9000 }
  ],
  "totalAmount": 17500,
  "currency": "KRW"
}
```

### 회의 녹음 요약
```bash
curl -F "file=@multimodal/src/test/resources/samples/meeting.wav" http://localhost:8086/api/multimodal/meeting
```

### 이미지 자유 질의
```bash
curl -F "file=@photo.jpg" -F "question=사진 속 물건들을 나열해줘" http://localhost:8086/api/multimodal/describe
```

### 지원 형식

| 구분 | MIME 타입 |
| :--- | :--- |
| 이미지 | `image/png`, `image/jpeg`, `image/webp`, `image/heic`, `image/heif` |
| 오디오 | `audio/wav`, `audio/mp3`, `audio/aiff`, `audio/aac`, `audio/ogg`, `audio/flac` |

> 인라인 데이터 요청은 전체 20MB 이하로 제한되므로 업로드 크기를 15MB로 제한했습니다. 이미지는 긴 변 기준 1~2천 픽셀 정도로 줄이고, 오디오는 16kHz 모노로 변환하면 토큰과 전송량을 크게 줄일 수 있습니다.

---

## ✅ 테스트

```bash
./gradlew :multimodal:test
```

- `MediaFileTests`: MIME 별칭 정규화, 확장자 추론, 미지원 형식 거부
- `MultimodalServiceTests`: Fake `ChatModel`로 `Media` 첨부 여부와 DTO 변환 검증
- `MultimodalIntegrationTests`: `SPRING_AI_GOOGLE_GENAI_API_KEY`가 있을 때만 실행. Java2D로 그린 영수증 PNG와 `samples/meeting.wav`(macOS `say`로 만든 한국어 회의 음성)를 실제 Gemini로 분석
