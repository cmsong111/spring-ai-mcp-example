package io.github.cmsong111.multimodal.dto

import com.fasterxml.jackson.annotation.JsonPropertyDescription

/**
 * 회의 녹음에서 추출한 회의록
 */
data class MeetingMinutes(
    @field:JsonPropertyDescription("회의 주제를 나타내는 한 줄 제목")
    val title: String,

    @field:JsonPropertyDescription("회의 내용 요약 (3문장 이내)")
    val summary: String,

    @field:JsonPropertyDescription("발언자 또는 언급된 참석자 이름 목록")
    val participants: List<String>,

    @field:JsonPropertyDescription("결정 사항 목록")
    val decisions: List<String>,

    @field:JsonPropertyDescription("후속 조치 목록")
    val actionItems: List<ActionItem>,
)

data class ActionItem(
    @field:JsonPropertyDescription("담당자 이름. 알 수 없으면 null")
    val owner: String?,

    @field:JsonPropertyDescription("해야 할 일")
    val task: String,

    @field:JsonPropertyDescription("기한 (언급된 표현 그대로, 예: 수요일까지). 없으면 null")
    val dueDate: String?,
)
