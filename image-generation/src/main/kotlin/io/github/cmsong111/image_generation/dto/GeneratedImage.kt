package io.github.cmsong111.image_generation.dto

/**
 * ImageModel 호출 결과로 얻은 이미지 바이너리와 부가 정보
 *
 * @property bytes 디코딩된 이미지 바이트
 * @property mimeType 이미지 MIME 타입 (예: image/png)
 * @property modelText 이미지와 함께 반환된 모델의 텍스트 응답 (거절 사유 등)
 */
class GeneratedImage(
    val bytes: ByteArray,
    val mimeType: String,
    val modelText: String?,
)
