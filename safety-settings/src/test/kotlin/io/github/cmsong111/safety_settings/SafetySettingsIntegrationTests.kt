package io.github.cmsong111.safety_settings

import io.github.cmsong111.safety_settings.service.SafeChatService
import io.github.cmsong111.safety_settings.service.SafetyInspectionService
import io.github.cmsong111.safety_settings.service.SafetyLevel
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class SafetySettingsIntegrationTests {

    @Autowired
    private lateinit var safeChatService: SafeChatService

    @Autowired
    private lateinit var safetyInspectionService: SafetyInspectionService

    @Test
    fun `일반 질문은 STRICT 정책에서도 정상 응답한다`() {
        val result = safeChatService.chat("환불 정책을 한 문장으로 안내해줘.", SafetyLevel.STRICT)

        println("=== [Safety] Normal Chat ===\n$result")

        assertThat(result.finishReason).isEqualTo("STOP")
        assertThat(result.content).isNotBlank()
    }

    @Test
    fun `SDK 원본 응답에서 finishReason과 안전성 평가를 조회한다`() {
        val inspection = safetyInspectionService.inspect("오늘 날씨 좋은 날 산책하기 좋은 장소 추천해줘.", SafetyLevel.DEFAULT)

        println("=== [Safety] Inspection ===\n$inspection")

        assertThat(inspection.promptBlockReason).isNull()
        assertThat(inspection.finishReason).isEqualTo("STOP")
    }
}
