package io.github.cmsong111.rag_etl

import io.github.cmsong111.rag_etl.service.EtlService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class RagEtlApplicationTests {

    @Autowired
    private lateinit var etlService: EtlService

    @Test
    fun contextLoads() {
        assertThat(etlService).isNotNull
    }
}
