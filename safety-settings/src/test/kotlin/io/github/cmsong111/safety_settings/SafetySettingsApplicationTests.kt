package io.github.cmsong111.safety_settings

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.google.genai.GoogleGenAiChatModel
import org.springframework.ai.google.genai.common.GoogleGenAiSafetySetting.HarmBlockThreshold
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean

@SpringBootTest
class SafetySettingsApplicationTests {

    @MockitoBean
    private lateinit var chatClient: ChatClient

    @Autowired
    private lateinit var chatModel: GoogleGenAiChatModel

    @Test
    fun `application yaml의 전역 safety-settings가 ChatModel 기본 옵션에 바인딩된다`() {
        val options = chatModel.options

        assertThat(options.safetySettings).hasSize(4)
        assertThat(options.safetySettings).allSatisfy {
            assertThat(it.threshold).isEqualTo(HarmBlockThreshold.BLOCK_MEDIUM_AND_ABOVE)
        }
    }
}
