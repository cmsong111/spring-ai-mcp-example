package io.github.cmsong111.image_generation

import io.github.cmsong111.image_generation.dto.ImageGenerationRequest
import io.github.cmsong111.image_generation.service.ImageGenerationService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import java.nio.file.Files
import java.nio.file.Path

@SpringBootTest(properties = ["image.storage.local.base-dir=build/test-generated-images"])
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class ImageGenerationIntegrationTests {

    @Autowired
    private lateinit var imageGenerationService: ImageGenerationService

    @Test
    fun `Gemini 이미지 모델로 16대9 썸네일 생성`() {
        val image = imageGenerationService.generate(
            ImageGenerationRequest(
                prompt = "A minimal flat illustration of a friendly robot reading a book, pastel colors",
                aspectRatio = "16:9",
            )
        )

        val output = Path.of("build/test-generated-images/integration-thumbnail.png")
        Files.createDirectories(output.parent)
        Files.write(output, image.bytes)
        println("=== [ImageGeneration] ${image.mimeType}, ${image.bytes.size} bytes -> ${output.toAbsolutePath()}")
        println("Model text: ${image.modelText}")

        assertThat(image.bytes).isNotEmpty
        assertThat(image.mimeType).startsWith("image/")
    }
}
