package com.quangthe.gvcn.data

data class ColumnHeader(
    val index: Int,
    val letter: String,
    val text: String
)

data class SheetHeaders(
    val sheetName: String,
    val headerRow: Int,
    val columns: List<ColumnHeader>
)

data class SheetConfig(
    val subject: String,
    val startRow: Int,
    val startColumnLetter: String = "", // Cột điểm (KT)
    val remarkColumnLetter: String = "",
    val nameColumnLetter: String = "",
    val name2ColumnLetter: String = "",
    val nameColumnIndex: Int = -1,
    val scoreColumnIndex: Int = -1, // Cột điểm (KT)
    val gradeColumnIndex: Int = -1, // Cột xếp loại (XL)
    val remarkColumnIndex: Int = -1,
    val nlpcMode: NlpcMode = NlpcMode.NONE
)

data class StudentRow(
    val rowIndex: Int,
    val sheetName: String,
    val studentName: String,
    val grade: String,
    val remark: String,
    val rawCells: List<String> = emptyList()
)

enum class CellInputType {
    SCORE, GRADE, REMARK, TEXT, NLPC, REMARK_NLPC
}

enum class NlpcMode { NONE, GRADE, REMARK }

data class ActiveCellState(
    val rowIndex: Int,
    val sheetName: String,
    val colIndex: Int,
    val currentValue: String,
    val inputType: CellInputType,
    val studentName: String = ""
)

fun detectInputType(col: ColumnHeader, config: SheetConfig?): CellInputType {
    val t = ExcelUtils.norm(col.text)
    return when {
        ExcelKeywords.GRADE_SCORE.any { t.contains(it) } -> CellInputType.SCORE
        ExcelKeywords.GRADE_XL.any { t.contains(it) } -> CellInputType.GRADE
        ExcelKeywords.REMARK_NLPC.any { t.contains(it) } -> CellInputType.REMARK_NLPC
        ExcelKeywords.REMARK.any { t.contains(it) } -> {
            if (config?.nlpcMode != NlpcMode.NONE) CellInputType.REMARK_NLPC
            else CellInputType.REMARK
        }
        ExcelKeywords.NLPC_SUB_ITEMS.any { t.contains(it) } ||
        t.contains("nlpc") || t.contains("năng lực") || t.contains("phẩm chất") -> {
            when (config?.nlpcMode) {
                NlpcMode.REMARK -> CellInputType.REMARK_NLPC
                else -> CellInputType.NLPC
            }
        }
        col.index == config?.gradeColumnIndex -> CellInputType.GRADE
        col.index == config?.remarkColumnIndex -> CellInputType.REMARK
        else -> CellInputType.TEXT
    }
}

data class DetectionLog(
    val sheetName: String,
    val headerRow: Int?,
    val nameCol: String?,
    val nameSpan: Int = 1,
    val ktCol: String?,
    val xlCol: String?,
    val remarkCol: String?,
    val studentCount: Int,
    val rawHeader: String? = null,
    val samples: List<String> = emptyList()
)
