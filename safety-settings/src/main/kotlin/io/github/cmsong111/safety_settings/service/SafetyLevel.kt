package io.github.cmsong111.safety_settings.service

import org.springframework.ai.google.genai.common.GoogleGenAiSafetySetting.HarmBlockThreshold

/**
 * 서비스에서 사용할 안전성 정책 단계
 *
 * Gemini의 HarmBlockThreshold를 비즈니스 용어로 감싼 것입니다.
 * 임계값이 낮을수록(LOW_AND_ABOVE) 더 많은 콘텐츠를 차단합니다.
 */
enum class SafetyLevel(val threshold: HarmBlockThreshold) {
    /** 유해 가능성이 낮음 이상이면 차단 (아동/교육 서비스 등) */
    STRICT(HarmBlockThreshold.BLOCK_LOW_AND_ABOVE),

    /** 유해 가능성이 중간 이상이면 차단 (일반 서비스 기본값) */
    DEFAULT(HarmBlockThreshold.BLOCK_MEDIUM_AND_ABOVE),

    /** 유해 가능성이 높을 때만 차단 (보안 연구, 의료 상담 등) */
    RELAXED(HarmBlockThreshold.BLOCK_ONLY_HIGH)
}
