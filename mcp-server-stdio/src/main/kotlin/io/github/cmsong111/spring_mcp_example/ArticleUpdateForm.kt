package io.github.cmsong111.spring_mcp_example

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyDescription

@JsonIgnoreProperties(ignoreUnknown = true)
data class ArticleUpdateForm(
    @field:JsonProperty("id", required = true)
    @field:JsonPropertyDescription("수정할 아티클의 ID")
    val id: Long = 0L,

    @field:JsonProperty("title", required = true)
    @field:JsonPropertyDescription("수정할 제목, null이면 기존 제목 유지")
    val title: String = "",

    @field:JsonProperty("content", required = true)
    @field:JsonPropertyDescription("수정할 본문, null이면 기존 본문 유지")
    val content: String = "",
)

