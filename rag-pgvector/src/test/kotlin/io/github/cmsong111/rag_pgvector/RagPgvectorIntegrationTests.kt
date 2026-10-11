package io.github.cmsong111.rag_pgvector

import io.github.cmsong111.rag_pgvector.dto.AskRequest
import io.github.cmsong111.rag_pgvector.service.RagService
import io.github.cmsong111.rag_pgvector.service.SampleDocuments
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

/**
 * 실제 Gemini 임베딩(gemini-embedding-001) + Gemini 챗 + pgvector 컨테이너를 사용하는 End-to-End RAG 테스트
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class RagPgvectorIntegrationTests {

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres = PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg17").asCompatibleSubstituteFor("postgres")
        )
    }

    @Autowired
    private lateinit var ragService: RagService

    @Test
    fun `사내 문서에만 있는 내용을 출처와 함께 답변한다`() {
        ragService.addDocuments(SampleDocuments.ALL)

        val searchResults = ragService.search(AskRequest("비밀번호는 얼마나 자주 바꿔야 하나요?", topK = 3, similarityThreshold = 0.3))
        println("=== [RAG] Similarity Search ===")
        searchResults.forEach { println("score=${it.score} | ${it.metadata["file_name"]} | ${it.text}") }
        assertThat(searchResults.first().metadata["file_name"]).isEqualTo("security-policy.pdf")

        val response = ragService.ask(AskRequest("남은 연차는 내년으로 이월할 수 있나요?", filterExpression = "department == 'HR'"))
        println("=== [RAG] Answer ===")
        println(response.answer)
        response.sources.forEach { println("source: ${it.metadata["file_name"]} | ${it.text}") }

        assertThat(response.sources).isNotEmpty
        assertThat(response.sources).allSatisfy { assertThat(it.metadata["department"]).isEqualTo("HR") }
        assertThat(response.answer).contains("이월")
    }
}
