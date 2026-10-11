package io.github.cmsong111.structured_output

import com.google.genai.types.Schema
import io.github.cmsong111.structured_output.converter.GeminiBeanOutputConverter
import io.github.cmsong111.structured_output.dto.ReadingCuration
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.converter.BeanOutputConverter

class GeminiBeanOutputConverterTests {

    @Test
    fun `기본 BeanOutputConverter 스키마는 Gemini Schema로 변환되면 재사용 Enum 제약이 사라진다`() {
        val schema = BeanOutputConverter(ReadingCuration::class.java).jsonSchema
        assertThat(schema).contains("\$ref")

        val level = Schema.fromJson(schema).properties().get()["targetLevel"]!!
        assertThat(level.enum_()).isEmpty
        assertThat(level.type()).isEmpty
    }

    @Test
    fun `GeminiBeanOutputConverter는 ref를 펼쳐 Enum 제약을 유지한다`() {
        val schema = GeminiBeanOutputConverter(ReadingCuration::class.java).jsonSchema
        assertThat(schema).doesNotContain("\$ref").doesNotContain("\$defs")

        val gemini = Schema.fromJson(schema)
        val targetLevel = gemini.properties().get()["targetLevel"]!!
        assertThat(targetLevel.enum_().get()).containsExactly("BEGINNER", "INTERMEDIATE", "ADVANCED")
        assertThat(targetLevel.description().get()).isEqualTo("이 큐레이션이 대상으로 하는 독자 수준")

        val bookLevel = gemini.properties().get()["books"]!!.items().get().properties().get()["level"]!!
        assertThat(bookLevel.enum_().get()).containsExactly("BEGINNER", "INTERMEDIATE", "ADVANCED")
    }

    @Test
    fun `펼친 스키마로도 응답 JSON을 DTO로 변환할 수 있다`() {
        val converter = GeminiBeanOutputConverter(ReadingCuration::class.java)
        val result = converter.convert(
            """{"theme":"코틀린","targetLevel":"BEGINNER","curatorComment":"입문용",
               "books":[{"title":"Kotlin in Action","author":"Dmitry Jemerov","publishedYear":2017,
               "level":"INTERMEDIATE","category":"PROGRAMMING","keyTakeaways":["a","b","c"]}]}"""
        )
        assertThat(result.books.first().title).isEqualTo("Kotlin in Action")
    }
}
