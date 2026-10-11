package io.github.cmsong111.image_generation

import io.github.cmsong111.image_generation.dto.ImageGenerationRequest
import io.github.cmsong111.image_generation.service.ImageGenerationException
import io.github.cmsong111.image_generation.service.ImageGenerationService
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.ai.google.genai.image.GoogleGenAiImageGenerationMetadata
import org.springframework.ai.google.genai.image.GoogleGenAiImageOptions
import org.springframework.ai.image.Image
import org.springframework.ai.image.ImageGeneration
import org.springframework.ai.image.ImageModel
import org.springframework.ai.image.ImagePrompt
import org.springframework.ai.image.ImageResponse
import org.springframework.ai.image.ImageResponseMetadata
import java.util.Base64

class ImageGenerationServiceTests {

    @Test
    fun `Base64 응답을 이미지 바이트로 디코딩하고 옵션을 전달한다`() {
        val pngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)
        val imageModel = FakeImageModel(
            ImageResponse(
                listOf(
                    ImageGeneration(
                        Image(null, Base64.getEncoder().encodeToString(pngBytes)),
                        GoogleGenAiImageGenerationMetadata(null, null, "image/png", null),
                    )
                )
            )
        )
        val service = ImageGenerationService(imageModel)

        val result = service.generate(ImageGenerationRequest(prompt = "고양이", aspectRatio = "16:9"))

        assertThat(result.bytes).isEqualTo(pngBytes)
        assertThat(result.mimeType).isEqualTo("image/png")

        val options = imageModel.lastPrompt!!.options as GoogleGenAiImageOptions
        assertThat(options.aspectRatio).isEqualTo("16:9")
        assertThat(imageModel.lastPrompt!!.instructions.first().text).isEqualTo("고양이")
    }

    @Test
    fun `이미지 없이 텍스트만 반환되면 모델 응답을 담아 예외를 던진다`() {
        val metadata = ImageResponseMetadata().apply { put("text", "요청을 처리할 수 없습니다.") }
        val service = ImageGenerationService(FakeImageModel(ImageResponse(emptyList(), metadata)))

        assertThatThrownBy { service.generate(ImageGenerationRequest(prompt = "부적절한 요청")) }
            .isInstanceOf(ImageGenerationException::class.java)
            .hasMessageContaining("요청을 처리할 수 없습니다.")
    }

    private class FakeImageModel(private val response: ImageResponse) : ImageModel {
        var lastPrompt: ImagePrompt? = null

        override fun call(request: ImagePrompt): ImageResponse {
            lastPrompt = request
            return response
        }
    }
}
