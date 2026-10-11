package io.github.cmsong111.structured_output.dto

/**
 * BeanOutputConverter가 DTO 클래스로부터 만들어 내는 결과물
 *
 * @property format 프롬프트 방식(기본)에서 사용자 메시지 뒤에 덧붙여지는 포맷 지시문
 * @property jsonSchema 네이티브 방식에서 Gemini `responseJsonSchema`로 전달되는 JSON Schema
 */
data class OutputSchemaResponse(
    val format: String,
    val jsonSchema: String
)
