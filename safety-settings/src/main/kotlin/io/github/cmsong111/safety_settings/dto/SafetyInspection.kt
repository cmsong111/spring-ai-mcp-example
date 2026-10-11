package io.github.cmsong111.safety_settings.dto

/**
 * Google GenAI SDK 원본 응답에서 추출한 안전성 평가 결과
 *
 * @property promptBlockReason 프롬프트 단계 차단 사유 (차단되지 않았으면 null)
 * @property finishReason 응답 종료 사유 (STOP, SAFETY 등)
 * @property promptRatings 사용자 입력에 대한 카테고리별 평가
 * @property responseRatings 모델 응답에 대한 카테고리별 평가
 * @property text 차단되지 않은 경우의 응답 본문
 */
data class SafetyInspection(
    val promptBlockReason: String?,
    val finishReason: String?,
    val promptRatings: List<SafetyRatingView>,
    val responseRatings: List<SafetyRatingView>,
    val text: String?
)

data class SafetyRatingView(
    val category: String,
    val probability: String,
    val blocked: Boolean
)
