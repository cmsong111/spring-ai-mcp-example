package io.github.cmsong111.tool_search

import io.github.cmsong111.tool_search.service.ToolSearchService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class ToolSearchApplicationTests {

    @Autowired
    private lateinit var toolSearchService: ToolSearchService

    @Test
    fun `컨텍스트가 로드되고 15개 이상의 도구가 등록된다`() {
        assertThat(toolSearchService.registeredToolCount).isGreaterThanOrEqualTo(15)
    }
}
