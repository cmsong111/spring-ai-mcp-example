package io.github.cmsong111.structured_output.dto

/**
 * 단일 도서 추천 결과 (평면 구조 DTO)
 */
data class BookRecommendation(
    val title: String,
    val author: String,
    val genre: String,
    val summary: String,
    val reasonsToRead: List<String>
)
