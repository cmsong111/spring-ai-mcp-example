package io.github.cmsong111.structured_output.dto

import com.fasterxml.jackson.annotation.JsonPropertyDescription

/**
 * 주제별 도서 큐레이션 (중첩 객체 + List + Enum을 포함한 계층형 DTO)
 *
 * `@JsonPropertyDescription`은 BeanOutputConverter가 생성하는 JSON Schema의 `description`으로 들어가
 * 모델이 각 필드의 의미를 이해하는 힌트가 됩니다.
 */
data class ReadingCuration(
    @field:JsonPropertyDescription("큐레이션 주제")
    val theme: String,

    @field:JsonPropertyDescription("이 큐레이션이 대상으로 하는 독자 수준")
    val targetLevel: ReadingLevel,

    @field:JsonPropertyDescription("추천 도서 목록 (읽는 순서대로 정렬)")
    val books: List<CuratedBook>,

    @field:JsonPropertyDescription("큐레이터의 한 줄 코멘트")
    val curatorComment: String
)

data class CuratedBook(
    @field:JsonPropertyDescription("도서 제목")
    val title: String,

    @field:JsonPropertyDescription("저자")
    val author: String,

    @field:JsonPropertyDescription("최초 출간 연도 (예: 2008)")
    val publishedYear: Int,

    @field:JsonPropertyDescription("도서 난이도")
    val level: ReadingLevel,

    @field:JsonPropertyDescription("도서 분류 코드")
    val category: BookCategory,

    @field:JsonPropertyDescription("핵심 내용 3가지")
    val keyTakeaways: List<String>
)

enum class ReadingLevel {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED
}

enum class BookCategory {
    PROGRAMMING,
    ARCHITECTURE,
    DATABASE,
    DEVOPS,
    AI,
    SOFT_SKILL
}
