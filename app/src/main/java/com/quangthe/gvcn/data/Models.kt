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
    val startColumnLetter: String = "",
    val remarkColumnLetter: String = "",
    val nameColumnLetter: String = "",
    val name2ColumnLetter: String = "",
    val nameColumnIndex: Int = -1,
    val gradeColumnIndex: Int = -1,
    val remarkColumnIndex: Int = -1
)

data class StudentRow(
    val rowIndex: Int,
    val sheetName: String,
    val studentName: String,
    val grade: String,
    var remark: String,
    val rawCells: List<String> = emptyList()
)

enum class CellInputType {
    SCORE, GRADE, REMARK, TEXT, NLPC, REMARK_NLPC
}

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
        t.contains("kt") || t.contains("điểm") -> CellInputType.SCORE
        t.contains("xl") || t.contains("xếp loại") -> CellInputType.GRADE
        t.contains("nhận xét") || t.contains("nx") -> CellInputType.REMARK
        t.contains("nlpc") || t.contains("năng lực") -> CellInputType.NLPC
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
