package io.github.cmsong111.structured_output.converter

import org.springframework.ai.converter.BeanOutputConverter
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode

/**
 * Gemini 네이티브 구조화 출력용 BeanOutputConverter
 *
 * BeanOutputConverter는 여러 필드에서 재사용되는 타입(예: 같은 Enum을 두 필드에서 사용)을
 * `$defs` + `$ref`로 표현합니다. 그런데 Spring AI 2.0.1의 GoogleGenAiChatModel은 이 JSON Schema를
 * Gemini SDK의 `Schema` 객체로 변환하면서 `$ref`/`$defs`를 버리기 때문에,
 * 해당 필드는 타입과 enum 제약이 사라진 채 Gemini로 전달됩니다(예: "INTERMEDIATE" 대신 "중급" 응답).
 *
 * 이 컨버터는 `$ref`를 실제 정의로 펼친(inline) 스키마를 반환하여 제약이 그대로 전달되도록 합니다.
 */
class GeminiBeanOutputConverter<T : Any>(clazz: Class<T>) : BeanOutputConverter<T>(clazz) {

    private val inlinedSchema: String = JsonSchemaInliner.inline(super.getJsonSchema())

    override fun getJsonSchema(): String = inlinedSchema
}

/**
 * JSON Schema의 `$ref`(#/$defs/...)를 정의 내용으로 치환하고 `$defs`를 제거합니다.
 */
object JsonSchemaInliner {

    private const val DEFS = "\$defs"
    private const val REF = "\$ref"
    private const val REF_PREFIX = "#/\$defs/"

    private val jsonMapper = JsonMapper.builder().build()

    fun inline(jsonSchema: String): String {
        val root = jsonMapper.readTree(jsonSchema) as ObjectNode
        val defs = root.get(DEFS) as? ObjectNode ?: return jsonSchema

        val inlined = resolve(root, defs, depth = 0) as ObjectNode
        inlined.remove(DEFS)
        return jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(inlined)
    }

    private fun resolve(node: JsonNode, defs: ObjectNode, depth: Int): JsonNode {
        check(depth < 32) { "재귀적인 \$ref는 인라인할 수 없습니다." }

        return when (node) {
            is ObjectNode -> {
                val ref = node.get(REF)?.asString()
                val result: ObjectNode = if (ref != null && ref.startsWith(REF_PREFIX)) {
                    val target = defs.get(ref.removePrefix(REF_PREFIX))
                        ?: error("정의를 찾을 수 없습니다: $ref")
                    // 참조 대상 정의를 펼친 뒤, $ref 옆에 있던 description 등 나머지 속성을 덮어씁니다.
                    resolve(target, defs, depth + 1).deepCopy() as ObjectNode
                } else {
                    jsonMapper.createObjectNode()
                }
                node.properties()
                    .filter { (key, _) -> key != REF }
                    .forEach { (key, value) -> result.set(key, resolve(value, defs, depth + 1)) }
                result
            }

            is ArrayNode -> jsonMapper.createArrayNode().apply {
                node.forEach { add(resolve(it, defs, depth + 1)) }
            }

            else -> node
        }
    }
}
