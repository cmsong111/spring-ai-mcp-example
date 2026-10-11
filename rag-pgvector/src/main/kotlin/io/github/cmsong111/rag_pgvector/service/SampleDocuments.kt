package io.github.cmsong111.rag_pgvector.service

import io.github.cmsong111.rag_pgvector.dto.DocumentRequest

/**
 * 질의응답 실습용 가상의 사내 규정 문서 (실제 회사 규정이 아닙니다)
 */
object SampleDocuments {

    val ALL = listOf(
        DocumentRequest(
            text = "연차 휴가는 입사 1년 차에 15일이 부여되며, 3년 이상 근속 시 2년마다 1일씩 가산되어 최대 25일까지 부여됩니다.",
            metadata = mapOf("department" to "HR", "category" to "휴가", "year" to 2026, "file_name" to "employee-handbook.pdf"),
        ),
        DocumentRequest(
            text = "미사용 연차는 다음 해로 이월되지 않습니다. 회사는 매년 7월과 10월에 연차 사용 촉진 안내를 발송합니다.",
            metadata = mapOf("department" to "HR", "category" to "휴가", "year" to 2026, "file_name" to "employee-handbook.pdf"),
        ),
        DocumentRequest(
            text = "기본 근무 시간은 오전 9시부터 오후 6시까지이며, 유연근무제 신청자는 오전 8시에서 10시 사이에 출근 시간을 선택할 수 있습니다.",
            metadata = mapOf("department" to "HR", "category" to "근무", "year" to 2026, "file_name" to "employee-handbook.pdf"),
        ),
        DocumentRequest(
            text = "재택근무 시에는 회사가 지급한 노트북과 VPN을 통해서만 사내 시스템에 접속해야 하며, 공용 Wi-Fi 사용은 금지됩니다.",
            metadata = mapOf("department" to "SECURITY", "category" to "보안", "year" to 2026, "file_name" to "security-policy.pdf"),
        ),
        DocumentRequest(
            text = "업무용 비밀번호는 12자 이상이어야 하며 90일마다 변경해야 합니다. 동일한 비밀번호는 최근 5회 이내에 재사용할 수 없습니다.",
            metadata = mapOf("department" to "SECURITY", "category" to "보안", "year" to 2026, "file_name" to "security-policy.pdf"),
        ),
        DocumentRequest(
            text = "법인카드로 결제한 경비는 결제일로부터 7일 이내에 영수증을 첨부하여 전자결재로 정산해야 합니다. 1인당 식대 한도는 3만 원입니다.",
            metadata = mapOf("department" to "FINANCE", "category" to "경비", "year" to 2025, "file_name" to "expense-policy.pdf"),
        ),
    )
}
