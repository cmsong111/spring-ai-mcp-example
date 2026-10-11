package io.github.cmsong111.spring_mcp_example

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyDescription

@JsonIgnoreProperties(ignoreUnknown = true)
data class ArticleCreateForm(

    @field:JsonProperty("title", required = true)
    @field:JsonPropertyDescription("새 아티클의 제목입니다. (예: 'Spring AI 사용법')")
    val title: String = "",

    @field:JsonProperty("content", required = true)
    @field:JsonPropertyDescription("아티클의 본문 내용입니다. Markdown 형식을 지원할 수 있습니다.")
    val content: String = "",

    @field:JsonProperty("author", required = true)
    @field:JsonPropertyDescription("아티클 작성자의 이름 또는 닉네임입니다. (예: 'Gemini')")
    val author: String = "",
)
