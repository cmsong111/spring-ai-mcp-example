package io.github.cmsong111.generate_text.dto

data class GenerationRequest(
    val prompt: String,
    val systemPrompt: String? = null
)
