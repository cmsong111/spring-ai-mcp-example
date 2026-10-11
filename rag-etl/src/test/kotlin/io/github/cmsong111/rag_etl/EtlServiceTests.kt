package io.github.cmsong111.rag_etl

import io.github.cmsong111.rag_etl.dto.ChunkingOptions
import io.github.cmsong111.rag_etl.service.DocumentLoader
import io.github.cmsong111.rag_etl.service.EtlService
import io.github.cmsong111.rag_etl.transformer.ChunkOverlapTransformer
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.model.ChatModel
import org.springframework.beans.factory.ObjectProvider
import org.springframework.core.io.ClassPathResource
import org.mockito.Mockito.mock

/**
 * Gemini 호출 없이(enrichKeywords=false) 실행되는 ETL 파이프라인 단위 테스트
 */
class EtlServiceTests {

    @Suppress("UNCHECKED_CAST")
    private val etlService = EtlService(
        DocumentLoader(),
        mock(ObjectProvider::class.java) as ObjectProvider<ChatModel>,
    )

    @Test
    fun `PDF는 페이지 단위로 추출되고 청크마다 파일명과 페이지 번호가 보존된다`() {
        val pdf = TestPdfFactory.policyDocument(pageCount = 3, sentencesPerPage = 30)

        val response = etlService.process(
            "security-policy.pdf",
            pdf,
            ChunkingOptions(chunkSize = 200, department = "SECURITY", author = "김남주"),
        )

        assertThat(response.sourceDocuments).isEqualTo(3)
        assertThat(response.totalChunks).isGreaterThan(3)
        assertThat(response.chunks).allSatisfy { chunk ->
            assertThat(chunk.metadata["file_name"]).isEqualTo("security-policy.pdf")
            assertThat(chunk.metadata["source_type"]).isEqualTo("pdf")
            assertThat(chunk.metadata["department"]).isEqualTo("SECURITY")
            assertThat(chunk.metadata["author"]).isEqualTo("김남주")
            assertThat(chunk.metadata).containsKeys("page_number", "chunk_index", "total_chunks", "ingested_at")
        }
        assertThat(response.chunks.map { it.metadata["page_number"] }.toSet()).containsExactlyInAnyOrder(1, 2, 3)
    }

    @Test
    fun `청크 크기는 지정한 토큰 수를 크게 넘지 않는다`() {
        val pdf = TestPdfFactory.policyDocument(pageCount = 2, sentencesPerPage = 40)

        val response = etlService.process("policy.pdf", pdf, ChunkingOptions(chunkSize = 150))

        assertThat(response.chunks).allSatisfy { chunk ->
            assertThat(chunk.tokenCount).isLessThanOrEqualTo(150 + 10)
        }
    }

    @Test
    fun `오버랩을 설정하면 이전 청크의 마지막 문장이 다음 청크 앞에 덧붙는다`() {
        val pdf = TestPdfFactory.policyDocument(pageCount = 1, sentencesPerPage = 40)

        val plain = etlService.process("policy.pdf", pdf, ChunkingOptions(chunkSize = 150))
        val overlapped = etlService.process("policy.pdf", pdf, ChunkingOptions(chunkSize = 150, overlapTokens = 40))

        assertThat(overlapped.totalChunks).isEqualTo(plain.totalChunks)
        assertThat(overlapped.chunks.first().metadata).doesNotContainKey(ChunkOverlapTransformer.OVERLAP_TOKENS_METADATA)

        val second = overlapped.chunks[1]
        assertThat(second.metadata[ChunkOverlapTransformer.OVERLAP_TOKENS_METADATA] as Int).isBetween(1, 40)
        val lastSentenceOfFirst = plain.chunks[0].text.trim().split(Regex("(?<=[.!?])\\s+")).last()
        assertThat(second.text).startsWith(lastSentenceOfFirst)
    }

    @Test
    fun `Markdown은 수평선 단위로 분리되고 한글 본문이 그대로 보존된다`() {
        val markdown = ClassPathResource("docs/employee-handbook.md").contentAsByteArray

        val response = etlService.process("employee-handbook.md", markdown, ChunkingOptions(department = "HR"))

        assertThat(response.sourceDocuments).isGreaterThanOrEqualTo(3)
        assertThat(response.chunks.joinToString(" ") { it.text }).contains("연차 휴가는 입사 1년 차에 15일")
        assertThat(response.chunks).allSatisfy { chunk ->
            assertThat(chunk.metadata["file_name"]).isEqualTo("employee-handbook.md")
            assertThat(chunk.metadata["source_type"]).isEqualTo("markdown")
            assertThat(chunk.metadata["department"]).isEqualTo("HR")
        }
    }

    @Test
    fun `지원하지 않는 확장자는 예외가 발생한다`() {
        assertThatThrownBy { etlService.process("data.xlsx", ByteArray(10)) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }
}
