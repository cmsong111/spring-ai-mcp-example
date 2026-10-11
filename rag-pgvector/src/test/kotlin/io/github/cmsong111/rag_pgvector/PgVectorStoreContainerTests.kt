package io.github.cmsong111.rag_pgvector

import io.github.cmsong111.rag_pgvector.dto.AskRequest
import io.github.cmsong111.rag_pgvector.service.RagService
import io.github.cmsong111.rag_pgvector.service.SampleDocuments
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.document.Document
import org.springframework.ai.embedding.Embedding
import org.springframework.ai.embedding.EmbeddingModel
import org.springframework.ai.embedding.EmbeddingRequest
import org.springframework.ai.embedding.EmbeddingResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.springframework.jdbc.core.JdbcTemplate
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * 실제 pgvector 컨테이너에서 스키마 생성(HNSW, 768차원)과 메타데이터 필터 검색을 검증합니다.
 *
 * Gemini 임베딩 대신 결정적(deterministic) 가짜 EmbeddingModel을 사용하므로 API 키 없이 Docker만 있으면 실행됩니다.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class PgVectorStoreContainerTests {

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres = PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg17").asCompatibleSubstituteFor("postgres")
        )
    }

    @TestConfiguration
    class FakeEmbeddingConfig {
        @Bean
        fun embeddingModel(): EmbeddingModel = HashingEmbeddingModel(768)
    }

    @Autowired
    private lateinit var ragService: RagService

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @Test
    fun `vector_store 테이블이 768차원과 HNSW 인덱스로 생성되고 필터 검색이 동작한다`() {
        ragService.addDocuments(SampleDocuments.ALL)

        val columnType = jdbcTemplate.queryForObject(
            "SELECT format_type(atttypid, atttypmod) FROM pg_attribute WHERE attrelid = 'vector_store'::regclass AND attname = 'embedding'",
            String::class.java,
        )
        val indexDefs = jdbcTemplate.queryForList(
            "SELECT indexdef FROM pg_indexes WHERE tablename = 'vector_store'",
            String::class.java,
        )
        assertThat(columnType).isEqualTo("vector(768)")
        assertThat(indexDefs).anyMatch { it.orEmpty().contains("hnsw") && it.orEmpty().contains("vector_cosine_ops") }

        val results = ragService.search(
            AskRequest("비밀번호 변경 주기", topK = 10, similarityThreshold = 0.0, filterExpression = "department == 'SECURITY'")
        )
        assertThat(results).isNotEmpty
        assertThat(results).allSatisfy { assertThat(it.metadata["department"]).isEqualTo("SECURITY") }

        ragService.deleteByFilter("file_name == 'security-policy.pdf'")
        val afterDelete = ragService.search(
            AskRequest("비밀번호", topK = 10, similarityThreshold = 0.0, filterExpression = "department == 'SECURITY'")
        )
        assertThat(afterDelete).isEmpty()
    }

    /**
     * 글자 bi-gram을 해시하여 고정 차원 벡터로 만드는 테스트용 임베딩 모델
     */
    class HashingEmbeddingModel(private val dimensions: Int) : EmbeddingModel {

        override fun call(request: EmbeddingRequest): EmbeddingResponse {
            return EmbeddingResponse(request.instructions.mapIndexed { index, text -> Embedding(embed(text), index) })
        }

        override fun embed(document: Document): FloatArray = embed(document.text.orEmpty())

        override fun embed(text: String): FloatArray {
            val vector = FloatArray(dimensions)
            text.windowed(2, 1, partialWindows = true).forEach { gram ->
                vector[abs(gram.hashCode()) % dimensions] += 1f
            }
            val norm = sqrt(vector.sumOf { (it * it).toDouble() }).toFloat().takeIf { it > 0f } ?: 1f
            return FloatArray(dimensions) { vector[it] / norm }
        }

        override fun dimensions(): Int = dimensions
    }
}
