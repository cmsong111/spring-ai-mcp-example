package io.github.cmsong111.image_generation.dto

import org.springframework.ai.google.genai.image.GoogleGenAiImageOptions

/**
 * 이미지 생성 요청
 *
 * @property prompt 생성할 이미지에 대한 설명
 * @property aspectRatio 가로세로 비율 (예: "1:1", "16:9", "9:16", "4:3", "3:4")
 * @property imageSize 출력 해상도 (예: "1K", "2K") - 모델이 지원하는 경우에만 적용
 * @property personGeneration 사람 생성 허용 정책 - Vertex AI 모드 전용 (API 키 모드에서는 지정하면 예외 발생)
 */
data class ImageGenerationRequest(
    val prompt: String,
    val aspectRatio: String = "1:1",
    val imageSize: String? = null,
    val personGeneration: GoogleGenAiImageOptions.PersonGeneration? = null,
)
