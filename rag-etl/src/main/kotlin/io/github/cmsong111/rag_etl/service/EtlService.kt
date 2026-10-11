package io.github.cmsong111.rag_etl.service

import com.knuddels.jtokkit.Encodings
import com.knuddels.jtokkit.api.EncodingType
import io.github.cmsong111.rag_etl.dto.ChunkDto
import io.github.cmsong111.rag_etl.dto.ChunkResponse
import io.github.cmsong111.rag_etl.dto.ChunkingOptions
import io.github.cmsong111.rag_etl.transformer.ChunkOverlapTransformer
import io.github.cmsong111.rag_etl.transformer.SourceMetadataEnricher
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.document.Document
import org.springframework.ai.model.transformer.KeywordMetadataEnricher
import org.springframework.ai.transformer.splitter.TokenTextSplitter
import org.springframework.beans.factory.ObjectProvider
import org.springframework.stereotype.Service

/**
 * Extract(DocumentReader) ➔ Transform(TokenTextSplitter, Overlap, Metadata Enricher) 파이프라인
 *
 * Load 단계(VectorStore.add)는 rag-pgvector 모듈에서 다룹니다.
 */
@Service
class EtlService(
    private val documentLoader: DocumentLoader,
    private val chatModelProvider: ObjectProvider<ChatModel>,
) {

    private val encoding = Encodings.newLazyEncodingRegistry().getEncoding(EncodingType.CL100K_BASE)

    fun process(fileName: String, content: ByteArray, options: ChunkingOptions = ChunkingOptions()): ChunkResponse {
        // 1. Extract: 원본 파일 ➔ Document 목록 (PDF는 페이지 단위)
        val sourceDocuments = documentLoader.load(fileName, content)

        // 2. Transform: 토큰 기반 청킹
        val splitter = TokenTextSplitter.builder()
            .withChunkSize(options.chunkSize)
            .withMinChunkSizeChars(options.minChunkSizeChars)
            .withMinChunkLengthToEmbed(MIN_CHUNK_LENGTH_TO_EMBED)
            .withMaxNumChunks(MAX_NUM_CHUNKS)
            .withKeepSeparator(true)
            .build()

        // 3. Transform: 오버랩 ➔ 출처 메타데이터 ➔ (선택) Gemini 키워드 추출
        val transformers = buildList {
            add(splitter)
            add(ChunkOverlapTransformer(options.overlapTokens))
            add(
                SourceMetadataEnricher(
                    fileName = fileName,
                    sourceType = documentLoader.sourceType(fileName),
                    department = options.department,
                    author = options.author,
                )
            )
            if (options.enrichKeywords) {
                add(KeywordMetadataEnricher.builder(chatModelProvider.getObject()).keywordCount(5).build())
            }
        }

        val chunks = transformers.fold(sourceDocuments) { documents, transformer -> transformer.apply(documents) }

        return ChunkResponse(
            fileName = fileName,
            sourceDocuments = sourceDocuments.size,
            totalChunks = chunks.size,
            chunks = chunks.map { it.toDto() },
        )
    }

    private fun Document.toDto() = ChunkDto(
        id = id,
        tokenCount = encoding.countTokens(text.orEmpty()),
        text = text.orEmpty(),
        metadata = metadata.toSortedMap(),
    )

    companion object {
        private const val MIN_CHUNK_LENGTH_TO_EMBED = 5
        private const val MAX_NUM_CHUNKS = 10_000
    }
}
