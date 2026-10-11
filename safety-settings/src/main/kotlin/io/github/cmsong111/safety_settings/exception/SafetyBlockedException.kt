package io.github.cmsong111.safety_settings.exception

/**
 * Gemini 안전성 필터에 의해 요청 또는 응답이 차단되었을 때 발생하는 예외
 *
 * @property stage 차단 단계 (사용자 입력 단계 / 모델 응답 단계)
 * @property reason Gemini가 반환한 차단 사유 (예: SAFETY, PROHIBITED_CONTENT)
 */
class SafetyBlockedException(
    val stage: BlockStage,
    val reason: String
) : RuntimeException("Gemini safety filter blocked the $stage (reason=$reason)")

enum class BlockStage {
    /** 프롬프트 자체가 차단되어 후보 응답(candidate)이 하나도 생성되지 않은 경우 */
    PROMPT,

    /** 응답 생성 도중 finishReason이 SAFETY 등으로 종료된 경우 */
    RESPONSE
}
