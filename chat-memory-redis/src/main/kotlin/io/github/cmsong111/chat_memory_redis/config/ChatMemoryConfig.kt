package io.github.cmsong111.chat_memory_redis.config

import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor
import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.ai.chat.memory.MessageWindowChatMemory
import org.springframework.ai.chat.memory.repository.redis.RedisChatMemoryRepository
import org.springframework.ai.model.chat.memory.repository.redis.autoconfigure.RedisChatMemoryRepositoryProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import redis.clients.jedis.RedisClient

@Configuration
class ChatMemoryConfig {

    /**
     * Redis 기반 ChatMemoryRepository
     *
     * 자동 구성의 RedisChatMemoryRepository 빈은 `ChatMemory` 빈이 이미 있으면 생성되지 않습니다(@ConditionalOnMissingBean).
     * 슬라이딩 윈도우 크기를 직접 지정하려고 ChatMemory 빈을 등록하므로, 리포지토리도 직접 등록합니다.
     * RedisClient(Jedis)와 프로퍼티(spring.ai.chat.memory.repository.redis.*)는 자동 구성 빈을 그대로 사용합니다.
     *
     * metadataFields를 지정하지 않으면 `$.metadata.*` 전체가 TEXT로 인덱싱됩니다.
     * Gemini 응답(ASSISTANT) 메시지의 메타데이터에는 문자열이 아닌 값이 포함되어 있어 RediSearch 인덱싱에 실패하고,
     * 해당 메시지가 저장은 되지만 조회되지 않는 문제가 생깁니다. 그래서 인덱싱할 메타데이터 필드를 명시합니다.
     */
    @Bean
    fun redisChatMemoryRepository(
        jedisClient: RedisClient,
        properties: RedisChatMemoryRepositoryProperties
    ): RedisChatMemoryRepository {
        val builder = RedisChatMemoryRepository.builder()
            .jedisClient(jedisClient)
            .indexName(properties.indexName)
            .keyPrefix(properties.keyPrefix)
            .initializeSchema(properties.initializeSchema)
            .metadataFields(listOf(mapOf("name" to "messageType", "type" to "tag")))

        properties.timeToLive?.let { builder.timeToLive(it) }

        return builder.build()
    }

    /**
     * 슬라이딩 윈도우 ChatMemory
     *
     * 새 메시지가 추가되어 maxMessages를 초과하면 가장 오래된 메시지부터 제거한 뒤 Redis에 다시 저장합니다.
     */
    @Bean
    fun chatMemory(
        redisChatMemoryRepository: RedisChatMemoryRepository,
        chatMemoryProperties: ChatMemoryProperties
    ): ChatMemory {
        return MessageWindowChatMemory.builder()
            .chatMemoryRepository(redisChatMemoryRepository)
            .maxMessages(chatMemoryProperties.maxMessages)
            .build()
    }

    /**
     * MessageChatMemoryAdvisor를 기본 Advisor로 등록한 ChatClient
     *
     * 요청마다 conversationId에 해당하는 과거 대화를 불러와 프롬프트에 끼워 넣고,
     * 응답이 끝나면 USER/ASSISTANT 메시지를 ChatMemory에 저장합니다.
     */
    @Bean
    fun chatClient(builder: ChatClient.Builder, chatMemory: ChatMemory): ChatClient {
        return builder
            .defaultSystem("당신은 사용자와의 이전 대화를 기억하고 맥락에 맞게 답변하는 친절한 AI 어시스턴트입니다.")
            .defaultAdvisors(
                MessageChatMemoryAdvisor.builder(chatMemory).build(),
                SimpleLoggerAdvisor()
            )
            .build()
    }
}
