package io.github.cmsong111.chat_memory_redis

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.memory.MessageWindowChatMemory
import org.springframework.ai.chat.memory.repository.redis.RedisChatMemoryRepository
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.messages.UserMessage
import org.testcontainers.containers.GenericContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import redis.clients.jedis.RedisClient

/**
 * Redis 영속화 검증 (Docker 필요, API 키 불필요)
 *
 * Docker가 없으면 자동으로 건너뜁니다.
 */
@Testcontainers(disabledWithoutDocker = true)
class RedisChatMemoryRepositoryTests {

    companion object {
        @Container
        @JvmStatic
        val redis: GenericContainer<*> = GenericContainer("redis:8").withExposedPorts(6379)
    }

    private lateinit var jedisClient: RedisClient

    @BeforeEach
    fun setUp() {
        jedisClient = RedisClient.builder().hostAndPort(redis.host, redis.getMappedPort(6379)).build()
        jedisClient.flushAll()
    }

    @AfterEach
    fun tearDown() {
        jedisClient.close()
    }

    private fun newChatMemory(maxMessages: Int = 10): MessageWindowChatMemory {
        val repository = RedisChatMemoryRepository.builder()
            .jedisClient(jedisClient)
            .build()
        return MessageWindowChatMemory.builder()
            .chatMemoryRepository(repository)
            .maxMessages(maxMessages)
            .build()
    }

    @Test
    fun `대화 이력이 Redis에 저장되어 새 인스턴스에서도 조회된다`() {
        newChatMemory().add("session-1", listOf(UserMessage("내 이름은 김남주야."), AssistantMessage("반가워요, 김남주님!")))

        // 서버 재기동 상황: 새 리포지토리/메모리 인스턴스로 다시 조회
        val restored = newChatMemory().get("session-1")

        assertThat(restored.map { it.text }).containsExactly("내 이름은 김남주야.", "반가워요, 김남주님!")
        assertThat(jedisClient.keys("chat-memory:session-1:*")).hasSize(2)
    }

    @Test
    fun `슬라이딩 윈도우를 넘은 메시지는 Redis에서도 제거된다`() {
        val chatMemory = newChatMemory(maxMessages = 4)
        (1..3).forEach {
            chatMemory.add("session-2", listOf(UserMessage("질문$it"), AssistantMessage("응답$it")))
        }

        assertThat(chatMemory.get("session-2").map { it.text })
            .containsExactly("질문2", "응답2", "질문3", "응답3")
        assertThat(jedisClient.keys("chat-memory:session-2:*")).hasSize(4)
    }

    @Test
    fun `conversationId별로 세션이 격리된다`() {
        val chatMemory = newChatMemory()
        chatMemory.add("user-a", listOf(UserMessage("A의 질문")))
        chatMemory.add("user-b", listOf(UserMessage("B의 질문")))

        assertThat(chatMemory.get("user-a").map { it.text }).containsExactly("A의 질문")
        assertThat(chatMemory.get("user-b").map { it.text }).containsExactly("B의 질문")

        chatMemory.clear("user-a")
        assertThat(chatMemory.get("user-a")).isEmpty()
        assertThat(chatMemory.get("user-b")).hasSize(1)
    }

    @Test
    fun `문자열이 아닌 메타데이터가 있는 ASSISTANT 메시지도 metadataFields 지정 시 조회된다`() {
        // Gemini 응답 메시지처럼 숫자/객체 메타데이터를 가진 메시지
        val assistant = AssistantMessage.builder()
            .content("반가워요, 김남주님!")
            .properties(mapOf("finishReason" to "STOP", "tokenCount" to 42, "candidate" to mapOf("index" to 0)))
            .build()

        // 기본 설정($.metadata.* TEXT 인덱스)에서는 인덱싱 실패로 조회되지 않음
        val defaultMemory = newChatMemory()
        defaultMemory.add("default-schema", listOf(UserMessage("안녕"), assistant))
        assertThat(defaultMemory.get("default-schema").map { it.text }).containsExactly("안녕")

        // metadataFields를 명시하면 정상 조회 (ChatMemoryConfig와 동일한 설정)
        jedisClient.flushAll()
        val repository = RedisChatMemoryRepository.builder()
            .jedisClient(jedisClient)
            .indexName("explicit-idx")
            .metadataFields(listOf(mapOf("name" to "messageType", "type" to "tag")))
            .build()
        val memory = MessageWindowChatMemory.builder().chatMemoryRepository(repository).maxMessages(10).build()
        memory.add("explicit-schema", listOf(UserMessage("안녕"), assistant))
        assertThat(memory.get("explicit-schema").map { it.text }).containsExactly("안녕", "반가워요, 김남주님!")
    }
}
