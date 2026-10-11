package io.github.cmsong111.safety_settings

import io.github.cmsong111.safety_settings.controller.SafetyController
import io.github.cmsong111.safety_settings.dto.SafeChatResponse
import io.github.cmsong111.safety_settings.exception.BlockStage
import io.github.cmsong111.safety_settings.exception.SafetyBlockedException
import io.github.cmsong111.safety_settings.exception.SafetyExceptionHandler
import io.github.cmsong111.safety_settings.service.SafeChatService
import io.github.cmsong111.safety_settings.service.SafetyInspectionService
import io.github.cmsong111.safety_settings.service.SafetyLevel
import io.github.cmsong111.safety_settings.service.SafetyPolicy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders

class SafetyControllerTests {

    private val safeChatService: SafeChatService = mock(SafeChatService::class.java)
    private val safetyInspectionService: SafetyInspectionService = mock(SafetyInspectionService::class.java)

    private lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUp() {
        mockMvc = MockMvcBuilders
            .standaloneSetup(SafetyController(safeChatService, safetyInspectionService, SafetyPolicy()))
            .setControllerAdvice(SafetyExceptionHandler())
            .build()
    }

    @Test
    fun `안전성 차단은 400 ProblemDetail로 변환된다`() {
        `when`(safeChatService.chat("유해한 요청", SafetyLevel.STRICT))
            .thenThrow(SafetyBlockedException(BlockStage.RESPONSE, "SAFETY"))

        mockMvc.perform(get("/api/safety/chat").param("message", "유해한 요청").param("level", "STRICT"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.detail").value("안전 가이드라인에 따라 처리할 수 없는 요청입니다."))
            .andExpect(jsonPath("$.stage").value("RESPONSE"))
            .andExpect(jsonPath("$.reason").value("SAFETY"))
    }

    @Test
    fun `정상 응답은 200으로 반환된다`() {
        `when`(safeChatService.chat("안녕", SafetyLevel.DEFAULT))
            .thenReturn(SafeChatResponse("안녕하세요!", "STOP", SafetyLevel.DEFAULT))

        mockMvc.perform(get("/api/safety/chat").param("message", "안녕"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content").value("안녕하세요!"))
            .andExpect(jsonPath("$.finishReason").value("STOP"))
    }

    @Test
    fun `정책 단계별 SafetySettings를 조회한다`() {
        mockMvc.perform(get("/api/safety/policy").param("level", "RELAXED"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(4))
            .andExpect(jsonPath("$[0].threshold").value("BLOCK_ONLY_HIGH"))
    }
}
