package io.github.cmsong111.generate_text.dto

/**
 * 요청 단위로 선택할 수 있는 모델 등급
 */
enum class ModelTier {
    /** 고속 응답용 경량 모델 (짧은 질의응답, 분류, 요약) */
    FAST,

    /** 복합 추론용 모델 (Thinking 활성화, 다단계 논리 문제) */
    REASONING
}
