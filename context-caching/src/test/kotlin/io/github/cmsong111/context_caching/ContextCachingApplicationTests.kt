package io.github.cmsong111.context_caching

import io.github.cmsong111.context_caching.service.ContextCachingService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.google.genai.cache.GoogleGenAiCachedContentService
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class ContextCachingApplicationTests {

    @Autowired
    private lateinit var contextCachingService: ContextCachingService

    @Autowired
    private lateinit var cachedContentService: GoogleGenAiCachedContentService

    @Test
    fun contextLoads() {
        assertThat(contextCachingService).isNotNull
        assertThat(cachedContentService).isNotNull
    }
}
