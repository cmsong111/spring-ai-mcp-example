package io.github.cmsong111.observability_evaluation.knowledge

import org.springframework.ai.document.Document
import org.springframework.stereotype.Component

/**
 * 예제용 인메모리 지식 베이스
 *
 * 실제 서비스에서는 VectorStore(PGvector 등)의 유사도 검색으로 대체됩니다.
 * 이 예제는 관측성과 품질 평가에 집중하기 위해 단순 키워드 매칭으로 문서를 검색합니다.
 */
@Component
class KnowledgeBase {

    private val documents: List<Document> = listOf(
        Document(
            "policy-annual-leave",
            "연차휴가 규정: 1년간 80% 이상 출근한 직원에게 15일의 유급 연차휴가를 부여한다. " +
                "3년 이상 근속 시 매 2년마다 1일씩 가산하며, 총 휴가 일수는 25일을 한도로 한다. " +
                "미사용 연차는 최대 5일까지 다음 해로 이월할 수 있다.",
            mapOf("source" to "취업규칙", "section" to "제20조")
        ),
        Document(
            "policy-remote-work",
            "재택근무 규정: 재택근무는 주 2회까지 신청할 수 있으며, 팀장 승인 후 전자결재로 확정된다. " +
                "재택근무일에도 코어타임(10시~16시)에는 메신저 응답이 가능해야 한다.",
            mapOf("source" to "근무제도 가이드", "section" to "2장")
        ),
        Document(
            "policy-expense",
            "경비 정산 규정: 법인카드 사용 내역은 사용일로부터 7일 이내에 영수증과 함께 정산해야 한다. " +
                "1인당 식대 한도는 야근 시 15,000원이며, 초과분은 개인 부담으로 한다.",
            mapOf("source" to "경비 규정", "section" to "제5조")
        ),
        Document(
            "policy-education",
            "교육 지원 규정: 직무 관련 외부 교육비는 연간 200만 원 한도 내에서 전액 지원한다. " +
                "교육 이수 후 2주 이내에 결과 보고서를 제출해야 한다.",
            mapOf("source" to "교육 규정", "section" to "제3조")
        )
    )

    fun all(): List<Document> = documents

    /**
     * 질문과 공통 키워드(2글자 이상 토큰)가 많은 순으로 상위 문서를 반환합니다.
     */
    fun search(query: String, topK: Int = 2): List<Document> {
        val keywords = tokenize(query)
        return documents
            .map { doc -> doc to tokenize(doc.text ?: "").count { token -> keywords.any { token.contains(it) || it.contains(token) } } }
            .filter { (_, score) -> score > 0 }
            .sortedByDescending { (_, score) -> score }
            .take(topK)
            .map { (doc, _) -> doc }
    }

    private fun tokenize(text: String): Set<String> =
        text.split(Regex("[^가-힣A-Za-z0-9]+"))
            .map { it.trim() }
            .filter { it.length >= 2 }
            .toSet()
}
