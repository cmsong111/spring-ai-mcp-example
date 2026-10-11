package io.github.cmsong111.rag_etl.dto

/**
 * 청킹(Chunking) 및 메타데이터 인리치먼트 옵션
 *
 * @property chunkSize 청크 하나의 목표 토큰 수 (TokenTextSplitter 기본값 800)
 * @property overlapTokens 이전 청크의 끝 문장을 다음 청크 앞에 덧붙일 최대 토큰 수 (0이면 오버랩 없음)
 * @property minChunkSizeChars 청크를 문장부호에서 자를 때 보장할 최소 글자 수
 * @property department 권한 필터링용 부서 메타데이터
 * @property author 작성자 메타데이터
 * @property enrichKeywords true면 Gemini(KeywordMetadataEnricher)로 청크별 키워드를 추출
 */
data class ChunkingOptions(
    val chunkSize: Int = 800,
    val overlapTokens: Int = 0,
    val minChunkSizeChars: Int = 350,
    val department: String? = null,
    val author: String? = null,
    val enrichKeywords: Boolean = false,
)
