package io.github.cmsong111.safety_settings.dto

import io.github.cmsong111.safety_settings.service.SafetyLevel

data class SafeChatResponse(
    val content: String,
    val finishReason: String,
    val safetyLevel: SafetyLevel
)
