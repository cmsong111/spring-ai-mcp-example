package io.github.cmsong111.search_grounding

import com.google.genai.Client
import io.github.cmsong111.search_grounding.service.SearchGroundingService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.ChatOptions
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.google.genai.GoogleGenAiChatOptions

/**
 * ChatClient 방식에서 Grounding 옵션이 실제 요청(Prompt)에 담기는지, 서버 측 도구 호출 메타데이터를 추출하는지 검증합니다.
 */
class ChatClientGroundingOptionsTests {

    @Test
    fun `googleSearchRetrieval 옵션이 요청에 포함되고, serverSideToolInvocations 메타데이터를 추출한다`() {
        val fakeChatModel = CapturingChatModel(
            AssistantMessage.builder()
                .content("검색 결과를 바탕으로 한 답변")
                .properties(
                    mapOf(
                        "serverSideToolInvocations" to listOf(
                            mapOf("type" to "toolCall", "toolType" to "GOOGLE_SEARCH", "args" to mapOf("queries" to listOf("오늘 환율")))
                        )
                    )
                )
                .build()
        )
        val service = SearchGroundingService(ChatClient.builder(fakeChatModel).build(), mock(Client::class.java), "test-model")

        val result = service.askWithChatClient("오늘 원달러 환율은?", includeToolInvocations = true)

        val sentOptions = fakeChatModel.lastPrompt!!.options as GoogleGenAiChatOptions
        assertThat(sentOptions.googleSearchRetrieval).isTrue()
        assertThat(sentOptions.includeServerSideToolInvocations).isTrue()
        assertThat(result.answer).isEqualTo("검색 결과를 바탕으로 한 답변")
        assertThat(result.serverSideToolInvocations).hasSize(1)
        assertThat(result.serverSideToolInvocations[0]["toolType"]).isEqualTo("GOOGLE_SEARCH")
    }

    private class CapturingChatModel(private val reply: AssistantMessage) : ChatModel {
        var lastPrompt: Prompt? = null

        override fun call(prompt: Prompt): ChatResponse {
            lastPrompt = prompt
            return ChatResponse(listOf(Generation(reply)))
        }

        override fun getOptions(): ChatOptions = GoogleGenAiChatOptions.builder().model("test-model").build()
    }
}
