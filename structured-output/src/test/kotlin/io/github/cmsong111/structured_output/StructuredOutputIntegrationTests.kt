package io.github.cmsong111.structured_output

import io.github.cmsong111.structured_output.service.StructuredOutputService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class StructuredOutputIntegrationTests {

    @Autowired
    private lateinit var structuredOutputService: StructuredOutputService

    @Test
    fun `프롬프트 기반 중첩 DTO 매핑 검증`() {
        val curation = structuredOutputService.curate("객체지향 설계와 리팩터링")

        println("=== [StructuredOutput] Prompt-based ===\n$curation")

        assertThat(curation).isNotNull
        assertThat(curation!!.books).isNotEmpty
        assertThat(curation.books).allSatisfy { assertThat(it.title).isNotBlank() }
    }

    @Test
    fun `네이티브 JSON Schema 중첩 DTO 매핑 검증`() {
        val curation = structuredOutputService.curateNative("분산 시스템 설계")

        println("=== [StructuredOutput] Provider-Native ===\n$curation")

        assertThat(curation).isNotNull
        assertThat(curation!!.books).isNotEmpty
        assertThat(curation.books).allSatisfy { assertThat(it.keyTakeaways).isNotEmpty }
    }

    @Test
    fun `제네릭 리스트 매핑 검증`() {
        val books = structuredOutputService.recommendBooks("데이터베이스 인덱스", 2)

        println("=== [StructuredOutput] List<CuratedBook> ===\n$books")

        assertThat(books).isNotEmpty
    }
}
