package com.quangthe.gvcn.data

object ExcelKeywords {
    val NAME_COMBINED = listOf("họ tên", "họ và tên")
    val NAME_FIRST = listOf("họ", "họ và đệm", "họ đệm", "họ và tên đệm")
    val NAME_LAST = listOf("tên")
    val GRADE_XL = listOf("xl", "xếp loại")
    val GRADE_SCORE = listOf("kt", "điểm ck", "kiểm tra", "điểm", "điểm gk")
    val REMARK = listOf("nx", "nhận xét")
    val REMARK_NLPC = listOf("nx nlpc", "nhận xét nlpc", "nhận xét về")
    val NLPC_SUB_ITEMS = listOf(
        "tự chủ", "giao tiếp", "hợp tác", "giải quyết", "sáng tạo",
        "yêu nước", "nhân ái", "chăm chỉ", "trung thực", "trách nhiệm",
        "ngôn ngữ", "tính toán", "khoa học", "công nghệ", "tin học",
        "thẩm mĩ", "thể chất"
    )
    const val GRADE_T = "T"
    const val GRADE_H = "H"
    const val GRADE_C = "C"
    val GRADE_VALUES = listOf(GRADE_T, GRADE_H, GRADE_C)

    fun normalizeGrade(input: String): String {
        val n = input.trim().uppercase()
        return when {
            n == "T" || n.contains("TỐT") || n == "HTT" -> GRADE_T
            n == "H" || n == "HT" || (n.contains("HOÀN THÀNH") && !n.contains("CHƯA")) -> GRADE_H
            n == "C" || n == "CHT" || n.contains("CHƯA") -> GRADE_C
            else -> ""
        }
    }

    val SCORE_PRIORITIES = listOf("ck2", "ck1", "ck", "gk2", "gk1")
    val SKIP_ROW_PATTERNS = Regex("họ|tên|stt|danh sách|lớp|năm học")
}
