package io.github.cmsong111.rag_etl

import io.github.cmsong111.rag_etl.dto.ChunkingOptions
import io.github.cmsong111.rag_etl.service.EtlService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.ai.model.transformer.KeywordMetadataEnricher
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.io.ClassPathResource

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class KeywordEnrichmentIntegrationTests {

    @Autowired
    private lateinit var etlService: EtlService

    @Test
    fun `Gemini KeywordMetadataEnricher로 청크별 키워드를 추출한다`() {
        val markdown = ClassPathResource("docs/employee-handbook.md").contentAsByteArray

        val response = etlService.process(
            "employee-handbook.md",
            markdown,
            ChunkingOptions(department = "HR", enrichKeywords = true),
        )

        response.chunks.forEach { chunk ->
            println("[${chunk.metadata["title"]}] keywords = ${chunk.metadata[KeywordMetadataEnricher.EXCERPT_KEYWORDS_METADATA_KEY]}")
        }
        assertThat(response.chunks).allSatisfy { chunk ->
            assertThat(chunk.metadata[KeywordMetadataEnricher.EXCERPT_KEYWORDS_METADATA_KEY] as String?).isNotBlank()
        }
    }
}
