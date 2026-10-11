package io.github.cmsong111.rag_etl.transformer

import org.springframework.ai.document.Document
import org.springframework.ai.document.DocumentTransformer
import java.time.Instant

/**
 * 검색 필터링과 권한 체크에 사용할 출처 메타데이터를 모든 청크에 주입하는 트랜스포머
 *
 * - source_type: pdf / markdown / text
 * - department, author: 업로드 시 전달한 값 (메타데이터 필터 표현식으로 검색 범위 제한에 활용)
 * - ingested_at: 적재 시각 (문서 갱신 시 재색인 판단 기준)
 */
class SourceMetadataEnricher(
    private val fileName: String,
    private val sourceType: String,
    private val department: String?,
    private val author: String?,
    private val ingestedAt: Instant = Instant.now(),
) : DocumentTransformer {

    override fun apply(documents: List<Document>): List<Document> {
        return documents.map { document ->
            val metadata = buildMap<String, Any> {
                putAll(document.metadata)
                putIfAbsent(FILE_NAME_METADATA, fileName)
                put("source_type", sourceType)
                put("ingested_at", ingestedAt.toString())
                department?.let { put("department", it) }
                author?.let { put("author", it) }
            }
            document.mutate().metadata(metadata).build()
        }
    }

    companion object {
        const val FILE_NAME_METADATA = "file_name"
    }
}
