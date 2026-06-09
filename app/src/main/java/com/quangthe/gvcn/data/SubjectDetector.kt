package com.quangthe.gvcn.data

object SubjectDetector {
    fun detect(sheetName: String): String {
        val n = ExcelUtils.norm(sheetName)
        return when {
            n.contains("toan") -> "Toán"
            n.contains("tieng viet") || n.contains("tv") -> "Tiếng Việt"
            n.contains("anh") -> "Tiếng Anh"
            n.contains("khoa hoc") -> "Khoa học"
            n.contains("ls") || n.contains("dl") || n.contains("su dia") -> "LS&ĐL"
            n.contains("dao duc") -> "Đạo đức"
            n.contains("tin") || n.contains("cong nghe") -> "Tin học & Công nghệ"
            n.contains("the chat") || n.contains("gdtc") -> "Giáo dục thể chất"
            n.contains("nghe thuat") || n.contains("am nhac") || n.contains("my thuat") -> "Nghệ thuật"
            n.contains("trai nghiem") || n.contains("hdtn") -> "HĐ Trải nghiệm"
            n.contains("tnxh") || n.contains("tn xh") || n.contains("tu nhien") -> "TN-XH"
            else -> "Toán"
        }
    }
}
