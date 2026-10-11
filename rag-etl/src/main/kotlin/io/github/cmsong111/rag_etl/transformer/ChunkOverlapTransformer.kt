package io.github.cmsong111.rag_etl.transformer

import com.knuddels.jtokkit.Encodings
import com.knuddels.jtokkit.api.EncodingType
import org.springframework.ai.document.Document
import org.springframework.ai.document.DocumentTransformer

/**
 * 청크 간 문맥 보존을 위한 오버랩(Chunk Overlap) 트랜스포머
 *
 * Spring AI 2.0.1의 TokenTextSplitter는 오버랩 옵션을 제공하지 않으므로,
 * 분할 직후 같은 원본 문서(parent_document_id)에서 나온 이전 청크의 마지막 문장들을
 * overlapTokens 한도 내에서 다음 청크 앞에 덧붙입니다.
 *
 * 토큰 단위로 자르지 않고 문장 단위로 덧붙이기 때문에, 한글처럼 멀티바이트 문자가
 * 토큰 경계에서 깨지는 문제가 없습니다.
 */
class ChunkOverlapTransformer(
    private val overlapTokens: Int,
) : DocumentTransformer {

    private val encoding = Encodings.newLazyEncodingRegistry().getEncoding(EncodingType.CL100K_BASE)

    override fun apply(documents: List<Document>): List<Document> {
        if (overlapTokens <= 0) return documents

        return documents.mapIndexed { index, current ->
            val previous = documents.getOrNull(index - 1)
            if (previous == null || previous.parentId() != current.parentId()) {
                return@mapIndexed current
            }

            val overlap = trailingSentences(previous.text.orEmpty())
            if (overlap.isBlank()) {
                current
            } else {
                current.mutate()
                    .text("$overlap ${current.text}")
                    .metadata(OVERLAP_TOKENS_METADATA, encoding.countTokens(overlap))
                    .build()
            }
        }
    }

    /**
     * 텍스트 끝에서부터 문장 단위로 거슬러 올라가며 overlapTokens 이내의 문장들을 반환합니다.
     */
    private fun trailingSentences(text: String): String {
        val sentences = text.split(SENTENCE_BOUNDARY).filter { it.isNotBlank() }
        val selected = ArrayDeque<String>()
        var tokens = 0
        for (sentence in sentences.asReversed()) {
            val sentenceTokens = encoding.countTokens(sentence)
            if (tokens + sentenceTokens > overlapTokens) break
            selected.addFirst(sentence.trim())
            tokens += sentenceTokens
        }
        return selected.joinToString(" ")
    }

    private fun Document.parentId(): Any? = metadata[PARENT_DOCUMENT_ID_METADATA]

    companion object {
        const val OVERLAP_TOKENS_METADATA = "overlap_tokens"
        private const val PARENT_DOCUMENT_ID_METADATA = "parent_document_id"
        private val SENTENCE_BOUNDARY = Regex("(?<=[.!?。])\\s+|\\n+")
    }
}
