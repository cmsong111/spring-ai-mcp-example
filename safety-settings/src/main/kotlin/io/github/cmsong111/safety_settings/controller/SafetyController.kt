package io.github.cmsong111.safety_settings.controller

import io.github.cmsong111.safety_settings.dto.SafeChatResponse
import io.github.cmsong111.safety_settings.dto.SafetyInspection
import io.github.cmsong111.safety_settings.service.SafeChatService
import io.github.cmsong111.safety_settings.service.SafetyInspectionService
import io.github.cmsong111.safety_settings.service.SafetyLevel
import io.github.cmsong111.safety_settings.service.SafetyPolicy
import org.springframework.ai.google.genai.common.GoogleGenAiSafetySetting
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/safety")
class SafetyController(
    private val safeChatService: SafeChatService,
    private val safetyInspectionService: SafetyInspectionService,
    private val safetyPolicy: SafetyPolicy
) {

    /**
     * 안전성 가드레일이 적용된 채팅
     * 차단 시 400 Bad Request(ProblemDetail)로 응답합니다.
     * 예시: GET /api/safety/chat?message=안녕하세요&level=STRICT
     */
    @GetMapping("/chat")
    fun chat(
        @RequestParam message: String,
        @RequestParam(defaultValue = "DEFAULT") level: SafetyLevel
    ): SafeChatResponse = safeChatService.chat(message, level)

    /**
     * 카테고리별 안전성 평가 점수 조회 (Google GenAI SDK 원본 응답)
     * 예시: GET /api/safety/inspect?message=...&level=DEFAULT
     */
    @GetMapping("/inspect")
    fun inspect(
        @RequestParam message: String,
        @RequestParam(defaultValue = "DEFAULT") level: SafetyLevel
    ): SafetyInspection = safetyInspectionService.inspect(message, level)

    /**
     * 정책 단계별로 Gemini에 전달되는 SafetySettings 조회
     * 예시: GET /api/safety/policy?level=STRICT
     */
    @GetMapping("/policy")
    fun policy(
        @RequestParam(defaultValue = "DEFAULT") level: SafetyLevel
    ): List<GoogleGenAiSafetySetting> = safetyPolicy.settingsFor(level)
}
