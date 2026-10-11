package io.github.cmsong111.search_grounding

import com.google.genai.types.Candidate
import com.google.genai.types.Content
import com.google.genai.types.GenerateContentResponse
import com.google.genai.types.GroundingChunk
import com.google.genai.types.GroundingChunkWeb
import com.google.genai.types.GroundingMetadata
import com.google.genai.types.GroundingSupport
import com.google.genai.types.Part
import com.google.genai.types.SearchEntryPoint
import com.google.genai.types.Segment
import io.github.cmsong111.search_grounding.service.GroundingMetadataMapper
import io.github.cmsong111.search_grounding.service.SearchGroundingService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/**
 * 실제 API 호출 없이, Gemini 응답 형태를 직접 만들어 groundingMetadata 추출 로직을 검증합니다.
 */
class GroundingMetadataMapperTests {

    @Test
    fun `groundingMetadata에서 검색 쿼리, 출처, 인용 정보를 추출한다`() {
        val metadata = GroundingMetadata.builder()
            .webSearchQueries(listOf("Spring AI 2.0 release"))
            .groundingChunks(
                listOf(
                    GroundingChunk.builder()
                        .web(GroundingChunkWeb.builder().title("spring.io").uri("https://vertexaisearch.cloud.google.com/grounding-api-redirect/abc").domain("spring.io").build())
                        .build()
                )
            )
            .groundingSupports(
                listOf(
                    GroundingSupport.builder()
                        .segment(Segment.builder().text("Spring AI 2.0이 출시되었습니다.").startIndex(0).endIndex(30).build())
                        .groundingChunkIndices(listOf(0))
                        .confidenceScores(listOf(0.92f))
                        .build()
                )
            )
            .searchEntryPoint(SearchEntryPoint.builder().renderedContent("<div>chip</div>").build())
            .build()

        val response = responseOf("Spring AI 2.0이 출시되었습니다.", metadata)

        val result = GroundingMetadataMapper.toGroundedAnswer(response)

        assertThat(result.grounded).isTrue()
        assertThat(result.answer).isEqualTo("Spring AI 2.0이 출시되었습니다.")
        assertThat(result.webSearchQueries).containsExactly("Spring AI 2.0 release")
        assertThat(result.sources).hasSize(1)
        assertThat(result.sources[0].title).isEqualTo("spring.io")
        assertThat(result.citations[0].sourceIndices).containsExactly(0)
        assertThat(result.searchEntryPointHtml).isEqualTo("<div>chip</div>")
    }

    @Test
    fun `groundingMetadata가 없으면 근거 없는 답변으로 표시한다`() {
        val response = responseOf("모델의 학습 지식만으로 생성한 답변", null)

        val result = GroundingMetadataMapper.toGroundedAnswer(response)

        assertThat(result.grounded).isFalse()
        assertThat(result.sources).isEmpty()
    }

    @Test
    fun `strict 모드에서는 출처 없는 답변을 안내 문구로 대체한다`() {
        val ungrounded = GroundingMetadataMapper.toGroundedAnswer(responseOf("근거 없는 답변", null))

        assertThat(SearchGroundingService.applyGroundingPolicy(ungrounded, strict = false).answer)
            .isEqualTo("근거 없는 답변")
        assertThat(SearchGroundingService.applyGroundingPolicy(ungrounded, strict = true).answer)
            .isEqualTo(SearchGroundingService.UNGROUNDED_MESSAGE)
    }

    private fun responseOf(text: String, metadata: GroundingMetadata?): GenerateContentResponse {
        val candidate = Candidate.builder()
            .content(Content.builder().role("model").parts(listOf(Part.fromText(text))).build())
            .let { if (metadata != null) it.groundingMetadata(metadata) else it }
            .build()
        return GenerateContentResponse.builder().candidates(listOf(candidate)).build()
    }
}
