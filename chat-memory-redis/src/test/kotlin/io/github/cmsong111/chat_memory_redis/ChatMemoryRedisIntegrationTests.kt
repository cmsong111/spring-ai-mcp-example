package io.github.cmsong111.chat_memory_redis

import io.github.cmsong111.chat_memory_redis.service.ChatMemoryService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.GenericContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

/**
 * 실제 Gemini + Redis(Testcontainers) 멀티턴 통합 테스트
 *
 * SPRING_AI_GOOGLE_GENAI_API_KEY가 설정되어 있고 Docker가 실행 중일 때만 동작합니다.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class ChatMemoryRedisIntegrationTests {

    companion object {
        @Container
        @JvmStatic
        val redis: GenericContainer<*> = GenericContainer("redis:8").withExposedPorts(6379)

        @DynamicPropertySource
        @JvmStatic
        fun redisProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.ai.chat.memory.repository.redis.host") { redis.host }
            registry.add("spring.ai.chat.memory.repository.redis.port") { redis.getMappedPort(6379) }
        }
    }

    @Autowired
    private lateinit var chatMemoryService: ChatMemoryService

    @Test
    fun `이전 대화를 기억하고 후속 질문에 답변한다`() {
        val conversationId = "it-session-${System.currentTimeMillis()}"

        chatMemoryService.chat(conversationId, "내 이름은 김남주야. 기억해둬.")
        val second = chatMemoryService.chat(conversationId, "내 이름이 뭐라고?")

        println("=== [ChatMemoryRedis] Multi-turn Recall ===")
        println("Answer: ${second.reply}")
        println("Stored messages: ${second.storedMessages}/${second.maxMessages}")
        println("===========================================")

        assertThat(second.reply).contains("김남주")
        assertThat(second.storedMessages).isEqualTo(4)
    }

    @Test
    fun `다른 세션은 이전 대화를 알지 못한다`() {
        val base = System.currentTimeMillis()
        chatMemoryService.chat("it-a-$base", "내 비밀 코드는 PINEAPPLE-42야.")
        val other = chatMemoryService.chat("it-b-$base", "내 비밀 코드가 뭐였지? 모르면 모른다고 답해.")

        println("Isolated answer: ${other.reply}")
        assertThat(other.reply).doesNotContain("PINEAPPLE-42")
    }
}
