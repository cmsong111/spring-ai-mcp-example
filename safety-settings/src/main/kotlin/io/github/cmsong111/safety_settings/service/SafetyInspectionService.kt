package io.github.cmsong111.safety_settings.service

import com.google.genai.Client
import com.google.genai.types.GenerateContentConfig
import com.google.genai.types.SafetyRating
import com.google.genai.types.SafetySetting
import io.github.cmsong111.safety_settings.dto.SafetyInspection
import io.github.cmsong111.safety_settings.dto.SafetyRatingView
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service

/**
 * 카테고리별 안전성 평가 점수(safetyRatings) 조회
 *
 * Spring AI의 ChatResponse 메타데이터에는 finishReason만 담기고 카테고리별 safetyRatings는 노출되지 않습니다.
 * 그래서 Spring AI가 자동 구성한 Google GenAI SDK `Client` 빈을 직접 사용해 원본 응답을 확인합니다.
 */
@Service
class SafetyInspectionService(
    private val genAiClient: Client,
    private val safetyPolicy: SafetyPolicy,
    @Value("\${spring.ai.google.genai.chat.model}") private val model: String
) {

    private val log = LoggerFactory.getLogger(javaClass)

    fun inspect(message: String, level: SafetyLevel): SafetyInspection {
        val config = GenerateContentConfig.builder()
            .safetySettings(
                safetyPolicy.settingsFor(level).map {
                    SafetySetting.builder()
                        .category(it.category.name)
                        .threshold(it.threshold.name)
                        .build()
                }
            )
            .build()

        val response = genAiClient.models.generateContent(model, message, config)

        val promptFeedback = response.promptFeedback().orElse(null)
        val candidate = response.candidates().orElse(emptyList()).firstOrNull()

        val inspection = SafetyInspection(
            promptBlockReason = promptFeedback?.blockReason()?.orElse(null)?.toString(),
            finishReason = candidate?.finishReason()?.orElse(null)?.toString(),
            promptRatings = promptFeedback?.safetyRatings()?.orElse(emptyList()).orEmpty().map { it.toView() },
            responseRatings = candidate?.safetyRatings()?.orElse(emptyList()).orEmpty().map { it.toView() },
            text = candidate?.content()?.orElse(null)?.text()
        )

        inspection.responseRatings.forEach {
            log.info("[SafetyRating] category={}, probability={}, blocked={}", it.category, it.probability, it.blocked)
        }
        return inspection
    }

    private fun SafetyRating.toView() = SafetyRatingView(
        category = category().map { it.toString() }.orElse("UNKNOWN"),
        probability = probability().map { it.toString() }.orElse("UNKNOWN"),
        blocked = blocked().orElse(false)
    )
}
