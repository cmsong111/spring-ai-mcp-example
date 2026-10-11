package io.github.cmsong111.multimodal.dto

import com.fasterxml.jackson.annotation.JsonPropertyDescription

/**
 * 영수증 이미지에서 추출한 구조화 데이터
 */
data class Receipt(
    @field:JsonPropertyDescription("상호명")
    val storeName: String,

    @field:JsonPropertyDescription("결제 일시 (ISO-8601, 예: 2026-10-11T12:30:00). 영수증에 없으면 null")
    val purchasedAt: String?,

    @field:JsonPropertyDescription("구매 품목 목록")
    val items: List<ReceiptItem>,

    @field:JsonPropertyDescription("최종 결제 금액")
    val totalAmount: Long,

    @field:JsonPropertyDescription("통화 코드 (ISO-4217, 예: KRW, USD)")
    val currency: String,
)

data class ReceiptItem(
    @field:JsonPropertyDescription("품목명")
    val name: String,

    @field:JsonPropertyDescription("수량")
    val quantity: Int,

    @field:JsonPropertyDescription("단가")
    val unitPrice: Long,

    @field:JsonPropertyDescription("품목 합계 금액 (수량 x 단가)")
    val amount: Long,
)
