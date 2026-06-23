package com.shenqi.weather.data.api

/**
 * 中国城市搜索查询词规范化。
 * Open-Meteo 对「义乌」有结果但「义乌市」无结果，需尝试多种后缀组合。
 */
object CitySearchNormalizer {

    private val chineseRegex = Regex("[\u4e00-\u9fff]")
    private val adminSuffix = Regex("(市|县|区|旗|盟|州)$")

    fun isChineseQuery(query: String): Boolean = chineseRegex.containsMatchIn(query)

    /** 生成待尝试的搜索关键词（去重、保持顺序） */
    fun variants(query: String): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        val result = linkedSetOf(trimmed)

        if (isChineseQuery(trimmed)) {
            val base = trimmed.replace(adminSuffix, "")
            if (base.isNotBlank() && base != trimmed) {
                result += base
            }
            if (!adminSuffix.containsMatchIn(trimmed)) {
                result += "${base}市"
                result += "${base}县"
                result += "${base}区"
            }
        }

        return result.toList()
    }
}
