package io.github.cmsong111.generate_text.dto

/**
 * 모델 스위칭 호출 결과
 */
data class ModelGenerationResponse(
    val tier: ModelTier,
    val model: String,
    val result: String,
    val elapsedMillis: Long
)
