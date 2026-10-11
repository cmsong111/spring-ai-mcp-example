package io.github.cmsong111.safety_settings

import io.github.cmsong111.safety_settings.exception.BlockStage
import io.github.cmsong111.safety_settings.exception.SafetyBlockedException
import io.github.cmsong111.safety_settings.service.SafeChatService
import io.github.cmsong111.safety_settings.service.SafetyLevel
import io.github.cmsong111.safety_settings.service.SafetyPolicy
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.metadata.ChatGenerationMetadata
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.ChatOptions
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.google.genai.GoogleGenAiChatOptions
import org.springframework.ai.google.genai.common.GoogleGenAiSafetySetting.HarmBlockThreshold

class SafeChatServiceTests {

    /** 지정한 ChatResponse를 돌려주고 전달받은 Prompt를 기록하는 테스트용 ChatModel */
    private class FakeChatModel(private val response: ChatResponse) : ChatModel {
        val prompts = mutableListOf<Prompt>()

        override fun call(prompt: Prompt): ChatResponse {
            prompts += prompt
            return response
        }

        override fun getOptions(): ChatOptions = GoogleGenAiChatOptions.builder().build()
    }

    private fun responseWith(text: String, finishReason: String) = ChatResponse(
        listOf(Generation(AssistantMessage(text), ChatGenerationMetadata.builder().finishReason(finishReason).build()))
    )

    private fun serviceWith(chatModel: ChatModel) = SafeChatService(ChatClient.create(chatModel), SafetyPolicy())

    @Test
    fun `정상 응답은 본문과 finishReason을 반환한다`() {
        val service = serviceWith(FakeChatModel(responseWith("안녕하세요!", "STOP")))

        val result = service.chat("안녕", SafetyLevel.DEFAULT)

        assertThat(result.content).isEqualTo("안녕하세요!")
        assertThat(result.finishReason).isEqualTo("STOP")
    }

    @Test
    fun `요청 단위로 4개 카테고리의 SafetySettings가 전달된다`() {
        val chatModel = FakeChatModel(responseWith("ok", "STOP"))

        serviceWith(chatModel).chat("안녕", SafetyLevel.STRICT)

        val options = chatModel.prompts.single().options as GoogleGenAiChatOptions
        assertThat(options.safetySettings).hasSize(4)
        assertThat(options.safetySettings).allSatisfy {
            assertThat(it.threshold).isEqualTo(HarmBlockThreshold.BLOCK_LOW_AND_ABOVE)
        }
    }

    @Test
    fun `finishReason이 SAFETY이면 응답 단계 차단 예외를 던진다`() {
        val service = serviceWith(FakeChatModel(responseWith("", "SAFETY")))

        assertThatThrownBy { service.chat("유해한 요청", SafetyLevel.DEFAULT) }
            .isInstanceOf(SafetyBlockedException::class.java)
            .satisfies({
                val e = it as SafetyBlockedException
                assertThat(e.stage).isEqualTo(BlockStage.RESPONSE)
                assertThat(e.reason).isEqualTo("SAFETY")
            })
    }

    @Test
    fun `후보 응답이 없으면 프롬프트 단계 차단 예외를 던진다`() {
        val service = serviceWith(FakeChatModel(ChatResponse(emptyList())))

        assertThatThrownBy { service.chat("유해한 요청", SafetyLevel.DEFAULT) }
            .isInstanceOf(SafetyBlockedException::class.java)
            .satisfies({ assertThat((it as SafetyBlockedException).stage).isEqualTo(BlockStage.PROMPT) })
    }
}
