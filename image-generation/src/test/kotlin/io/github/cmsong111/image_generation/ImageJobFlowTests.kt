package io.github.cmsong111.image_generation

import io.github.cmsong111.image_generation.domain.ImageJobStatus
import io.github.cmsong111.image_generation.dto.ImageGenerationRequest
import io.github.cmsong111.image_generation.service.ImageJobService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.BDDMockito.given
import org.springframework.ai.google.genai.image.GoogleGenAiImageGenerationMetadata
import org.springframework.ai.image.Image
import org.springframework.ai.image.ImageGeneration
import org.springframework.ai.image.ImageModel
import org.springframework.ai.image.ImagePrompt
import org.springframework.ai.image.ImageResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import java.util.Base64

@SpringBootTest(properties = ["image.storage.local.base-dir=build/test-generated-images"])
class ImageJobFlowTests {

    @MockitoBean
    private lateinit var imageModel: ImageModel

    @Autowired
    private lateinit var imageJobService: ImageJobService

    @Test
    fun `작업 접수 후 비동기로 이미지를 생성하고 저장한다`() {
        val bytes = byteArrayOf(9, 8, 7)
        given(imageModel.call(any(ImagePrompt::class.java))).willReturn(
            ImageResponse(
                listOf(
                    ImageGeneration(
                        Image(null, Base64.getEncoder().encodeToString(bytes)),
                        GoogleGenAiImageGenerationMetadata(null, null, "image/png", null),
                    )
                )
            )
        )

        val submitted = imageJobService.submit(ImageGenerationRequest(prompt = "썸네일"))
        assertThat(submitted.status).isEqualTo(ImageJobStatus.PENDING)

        val completed = awaitTerminalState(submitted.id)

        assertThat(completed.status).isEqualTo(ImageJobStatus.COMPLETED)
        assertThat(completed.mimeType).isEqualTo("image/png")
        assertThat(imageJobService.loadContent(completed)).isEqualTo(bytes)
    }

    private fun awaitTerminalState(jobId: String, timeoutMillis: Long = 5_000) =
        generateSequence { imageJobService.find(jobId)!! }
            .onEach { Thread.sleep(50) }
            .take((timeoutMillis / 50).toInt())
            .firstOrNull { it.status == ImageJobStatus.COMPLETED || it.status == ImageJobStatus.FAILED }
            ?: error("작업이 제한 시간 내에 끝나지 않았습니다: $jobId")
}
