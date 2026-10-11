package io.github.cmsong111.generate_text.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * 요청 단위 모델 스위칭에 사용할 모델 이름 설정 (app.models.*)
 */
@ConfigurationProperties(prefix = "app.models")
data class ModelProperties(
    /** 고속 응답용 경량 모델 */
    val fast: String = "gemini-3.5-flash-lite",
    /** 복합 추론용 모델 */
    val reasoning: String = "gemini-3.5-flash"
)
