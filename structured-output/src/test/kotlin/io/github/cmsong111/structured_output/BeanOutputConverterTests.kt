package io.github.cmsong111.structured_output

import io.github.cmsong111.structured_output.dto.BookCategory
import io.github.cmsong111.structured_output.dto.CuratedBook
import io.github.cmsong111.structured_output.dto.ReadingCuration
import io.github.cmsong111.structured_output.dto.ReadingLevel
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.converter.BeanOutputConverter
import org.springframework.core.ParameterizedTypeReference

class BeanOutputConverterTests {

    private val curationJson = """
        {
          "theme": "객체지향 설계",
          "targetLevel": "INTERMEDIATE",
          "books": [
            {
              "title": "Clean Code",
              "author": "Robert C. Martin",
              "publishedYear": 2008,
              "level": "BEGINNER",
              "category": "PROGRAMMING",
              "keyTakeaways": ["의미 있는 이름", "작은 함수", "주석보다 코드"]
            },
            {
              "title": "Domain-Driven Design",
              "author": "Eric Evans",
              "publishedYear": 2003,
              "level": "ADVANCED",
              "category": "ARCHITECTURE",
              "keyTakeaways": ["유비쿼터스 언어", "바운디드 컨텍스트", "애그리거트"]
            }
          ],
          "curatorComment": "코드 품질에서 시작해 도메인 모델링으로 확장합니다."
        }
    """.trimIndent()

    @Test
    fun `DTO로부터 Enum 값과 필수 필드가 포함된 JSON Schema를 생성한다`() {
        val converter = BeanOutputConverter(ReadingCuration::class.java)
        val schema = converter.jsonSchema

        assertThat(schema).contains("\"targetLevel\"", "\"books\"", "\"keyTakeaways\"")
        assertThat(schema).contains("BEGINNER", "INTERMEDIATE", "ADVANCED")
        assertThat(schema).contains("SOFT_SKILL")
        assertThat(schema).contains("\"required\"")
        assertThat(schema).contains("큐레이션 주제")
        assertThat(converter.format).contains(schema)
    }

    @Test
    fun `중첩 객체와 Enum이 포함된 응답을 DTO로 역직렬화한다`() {
        val converter = BeanOutputConverter(ReadingCuration::class.java)

        val curation = converter.convert(curationJson)

        assertThat(curation.targetLevel).isEqualTo(ReadingLevel.INTERMEDIATE)
        assertThat(curation.books).hasSize(2)
        assertThat(curation.books[0].category).isEqualTo(BookCategory.PROGRAMMING)
        assertThat(curation.books[1].level).isEqualTo(ReadingLevel.ADVANCED)
        assertThat(curation.books[1].publishedYear).isEqualTo(2003)
        assertThat(curation.books[0].keyTakeaways).containsExactly("의미 있는 이름", "작은 함수", "주석보다 코드")
    }

    @Test
    fun `마크다운 코드 블록으로 감싼 응답도 역직렬화한다`() {
        val converter = BeanOutputConverter(ReadingCuration::class.java)

        val curation = converter.convert("```json\n$curationJson\n```")

        assertThat(curation.theme).isEqualTo("객체지향 설계")
    }

    @Test
    fun `ParameterizedTypeReference로 제네릭 리스트를 역직렬화한다`() {
        val converter = BeanOutputConverter(object : ParameterizedTypeReference<List<CuratedBook>>() {})
        val json = """
            [
              {"title": "Designing Data-Intensive Applications", "author": "Martin Kleppmann", "publishedYear": 2017,
               "level": "ADVANCED", "category": "DATABASE", "keyTakeaways": ["복제", "파티셔닝", "트랜잭션"]}
            ]
        """.trimIndent()

        val books = converter.convert(json)

        assertThat(converter.jsonSchema).contains("\"type\" : \"array\"")
        assertThat(books).hasSize(1)
        assertThat(books[0]).isInstanceOf(CuratedBook::class.java)
        assertThat(books[0].category).isEqualTo(BookCategory.DATABASE)
    }
}
