package com.quangthe.gvcn.data

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.WorkbookFactory

data class FilePreview(
    val fileName: String,
    val sheetCount: Int,
    val totalRows: Int,
    val sheets: List<SheetInfo>
)

data class SheetInfo(
    val name: String,
    val rowCount: Int,
    val columnCount: Int
)

class ExcelParser(private val context: Context) {

    companion object {
        private const val TAG = "ExcelParser"
    }

    private fun selectBestCol(indices: List<Pair<Int, String>>): Int {
        if (indices.isEmpty()) return -1
        val priorities = ExcelKeywords.SCORE_PRIORITIES
        for (p in priorities) {
            val found = indices.find { it.second.contains(p) }
            if (found != null) return found.first
        }
        return indices.last().first
    }

    suspend fun extractHeaders(uri: Uri): List<SheetHeaders> = withContext(Dispatchers.IO) {
        val result = mutableListOf<SheetHeaders>()
        try {
            context.contentResolver.openInputStream(uri).use { inputStream ->
                if (inputStream == null) return@withContext emptyList()
                val workbook = WorkbookFactory.create(inputStream)
                val evaluator = workbook.creationHelper.createFormulaEvaluator()

                for (sheetIndex in 0 until workbook.numberOfSheets) {
                    val sheet = workbook.getSheetAt(sheetIndex)
                    val sheetName = sheet.sheetName
                    val merged = sheet.mergedRegions

                    // Tìm dòng đầu tiên không có ô nối merge → đó là dòng data (học sinh đầu tiên)
                    fun rowHasMerge(rIdx: Int): Boolean =
                        merged.any { rIdx in it.firstRow..it.lastRow }

                    fun isDataRow(rIdx: Int): Boolean {
                        val row = sheet.getRow(rIdx) ?: return false
                        if (rowHasMerge(rIdx)) return false
                        var cellCount = 0
                        for (c in 0 until (row.lastCellNum ?: 0)) {
                            if (ExcelUtils.getCellText(row, c.toInt(), evaluator).isNotBlank()) cellCount++
                        }
                        if (cellCount < 2) return false
                        // Kiểm tra cột A có số STT không
                        val colA = ExcelUtils.getCellText(row, 0, evaluator)
                        return colA.toIntOrNull() != null
                    }

                    var dataStartRow = -1
                    for (rIdx in 0..9) {
                        if (isDataRow(rIdx)) {
                            dataStartRow = rIdx
                            break
                        }
                    }

                    // Fallback: nếu không tìm được data row, dùng keyword detection cũ
                    if (dataStartRow == -1) {
                        Log.d(TAG, "[$sheetName] Không tìm thấy data row (no-merge), fallback keyword")
                        var headerRowIdx = -1
                        for (rIdx in 0..9) {
                            val row = sheet.getRow(rIdx) ?: continue
                            var hasName = false
                            for (cIdx in 0 until row.lastCellNum) {
                                val cellStr = ExcelUtils.getCellText(row, cIdx.toInt(), evaluator)
                                if (cellStr.isBlank()) continue
                                val nValue = ExcelUtils.norm(cellStr)
                                if (ExcelKeywords.NAME_COMBINED.any { nValue.contains(it) } ||
                                    (ExcelKeywords.NAME_FIRST.any { nValue == it || nValue.contains(it) } &&
                                     ExcelKeywords.NAME_LAST.any { nValue.contains(it) })
                                ) {
                                    hasName = true
                                }
                            }
                            if (hasName) { headerRowIdx = rIdx; break }
                        }
                        if (headerRowIdx == -1) continue

                        val headerRow = sheet.getRow(headerRowIdx)
                        val columns = mutableListOf<ColumnHeader>()
                        for (cIdx in 0 until (headerRow?.lastCellNum ?: 0)) {
                            val text = ExcelUtils.getCellText(headerRow, cIdx.toInt(), evaluator)
                            columns.add(ColumnHeader(cIdx.toInt(), ExcelUtils.indexToColumnLetter(cIdx.toInt()), text))
                        }
                        result.add(SheetHeaders(sheetName, headerRowIdx, columns))
                        continue
                    }

                    // Tìm header: dòng kế trên data row, cột nào trống thì nhìn lên trên
                    val headerRowIdx = dataStartRow - 1
                    val maxCol = (0..9).maxOfOrNull { sheet.getRow(it)?.lastCellNum?.toInt() ?: 0 } ?: 0

                    val columns = mutableListOf<ColumnHeader>()
                    for (cIdx in 0 until maxCol) {
                        var text = ""
                        // Đi lên từ headerRowIdx đến 0, lấy text đầu tiên tìm thấy
                        for (r in headerRowIdx downTo 0) {
                            val row = sheet.getRow(r) ?: continue
                            val t = ExcelUtils.getCellText(row, cIdx.toInt(), evaluator)
                            if (t.isNotBlank()) {
                                text = t
                                break
                            }
                        }
                        columns.add(ColumnHeader(cIdx.toInt(), ExcelUtils.indexToColumnLetter(cIdx.toInt()), text))
                    }
                    Log.d(TAG, "[$sheetName] dataStart=$dataStartRow header=$headerRowIdx cols=${
                        columns.joinToString(", ") { "${it.letter}:${it.text}" }}")
                    result.add(SheetHeaders(sheetName, headerRowIdx, columns))
                }
                workbook.close()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi extract headers", e)
        }
        result
    }

    private fun resolveColIndex(userConfig: SheetConfig?, letterField: String, indexField: Int, autoIdx: Int): Int {
        return when {
            userConfig != null && indexField >= 0 -> indexField
            userConfig != null && letterField.isNotBlank() -> ExcelUtils.columnLetterToIndex(letterField)
            autoIdx >= 0 -> autoIdx
            else -> -1
        }
    }

    suspend fun parseExcelForPreview(
        uri: Uri,
        sheetConfigs: Map<String, SheetConfig>,
        activeRemarks: Map<String, Map<String, List<String>>>
    ): Pair<List<StudentRow>, List<DetectionLog>> = withContext(Dispatchers.IO) {
        val allRows = mutableListOf<StudentRow>()
        val detectionLogs = mutableListOf<DetectionLog>()

        try {
            context.contentResolver.openInputStream(uri).use { inputStream ->
                if (inputStream == null) return@withContext Pair(emptyList(), emptyList())
                val workbook = WorkbookFactory.create(inputStream)
                val evaluator = workbook.creationHelper.createFormulaEvaluator()

                for (sheetIndex in 0 until workbook.numberOfSheets) {
                    val sheet = workbook.getSheetAt(sheetIndex)
                    val sheetName = sheet.sheetName

                    var headerRowIdx = -1
                    var nameColIdx = -1
                    var name1ColIdx = -1
                    var name2ColIdx = -1

                    val ktIndices = mutableListOf<Pair<Int, String>>()
                    val xlIndices = mutableListOf<Pair<Int, String>>()
                    var remarkColIdx = -1
                    var rawHeaderContent = ""

                    var detectedNameSpan = 1

                    for (rIdx in 0..9) {
                        val row = sheet.getRow(rIdx) ?: continue
                        val currentHeaderCells = mutableListOf<String>()

                        var tempNameColIdx = -1
                        var tempName1ColIdx = -1
                        var tempName2ColIdx = -1
                        val tempKtIndices = mutableListOf<Pair<Int, String>>()
                        val tempXlIndices = mutableListOf<Pair<Int, String>>()
                        var tempRemarkColIdx = -1

                        for (cIdx in 0 until row.lastCellNum) {
                            val cell = row.getCell(cIdx.toInt()) ?: continue
                            val cellStr = ExcelUtils.getCellText(row, cIdx.toInt(), evaluator)
                            val nValue = ExcelUtils.norm(cellStr)
                            currentHeaderCells.add("[$cellStr]")

                            if (cIdx.toInt() == 0 && (nValue == "stt" || nValue.toDoubleOrNull() != null)) continue

                            if (ExcelKeywords.NAME_COMBINED.any { nValue.contains(it) }) {
                                tempNameColIdx = cIdx.toInt()
                            } else if (ExcelKeywords.NAME_FIRST.any { nValue == it || nValue.contains(it) }) {
                                tempName1ColIdx = cIdx.toInt()
                            } else if (ExcelKeywords.NAME_LAST.any { nValue == it }) {
                                tempName2ColIdx = cIdx.toInt()
                            }

                            if (ExcelKeywords.GRADE_XL.any { nValue.contains(it) }) {
                                tempXlIndices.add(cIdx.toInt() to nValue)
                            }
                            if (ExcelKeywords.GRADE_SCORE.any { nValue.contains(it) }) {
                                tempKtIndices.add(cIdx.toInt() to nValue)
                            }
                            if (ExcelKeywords.REMARK.any { nValue.contains(it) }) {
                                tempRemarkColIdx = cIdx.toInt()
                            }
                        }

                        if (tempNameColIdx != -1 || (tempName1ColIdx != -1 && tempName2ColIdx != -1)) {
                            headerRowIdx = rIdx
                            nameColIdx = tempNameColIdx
                            name1ColIdx = tempName1ColIdx
                            name2ColIdx = tempName2ColIdx
                            ktIndices.addAll(tempKtIndices)
                            xlIndices.addAll(tempXlIndices)
                            remarkColIdx = tempRemarkColIdx
                            rawHeaderContent = currentHeaderCells.joinToString("")

                            if (nameColIdx != -1) {
                                val merge = sheet.mergedRegions.find { it.firstRow == rIdx && it.firstColumn == nameColIdx }
                                detectedNameSpan = if (merge != null) merge.lastColumn - merge.firstColumn + 1 else 1
                                if (detectedNameSpan == 1 && nameColIdx + 1 < row.lastCellNum) {
                                    val nextHeader = ExcelUtils.norm(row.getCell(nameColIdx + 1)?.toString() ?: "")
                                    if (nextHeader.isEmpty() || nextHeader == "tên") detectedNameSpan = 2
                                }
                            } else if (name1ColIdx != -1 && name2ColIdx != -1) {
                                detectedNameSpan = name2ColIdx - name1ColIdx + 1
                            }

                            if (remarkColIdx == -1) {
                                val lastScoreCol = maxOf(
                                    if (ktIndices.isNotEmpty()) ktIndices.maxOf { it.first } else -1,
                                    if (xlIndices.isNotEmpty()) xlIndices.maxOf { it.first } else -1
                                )
                                if (lastScoreCol != -1) {
                                    for (c in (lastScoreCol + 1) until row.lastCellNum.toInt() + 2) {
                                        val cell = row.getCell(c)
                                        if (cell == null || cell.toString().trim().isEmpty()) {
                                            remarkColIdx = c
                                            break
                                        }
                                    }
                                }
                            }
                            break
                        }
                    }

                    val autoKtColIdx = selectBestCol(ktIndices)
                    val autoXlColIdx = selectBestCol(xlIndices)

                    val userConfig = sheetConfigs[sheetName]
                    val finalNameColIdx = resolveColIndex(userConfig, userConfig?.nameColumnLetter ?: "", userConfig?.nameColumnIndex ?: -1, nameColIdx)
                    val finalName1ColIdx = if (userConfig != null && finalNameColIdx >= 0 && userConfig.nameColumnLetter.isNotBlank()) -1 else name1ColIdx
                    val finalName2ColIdx = if (userConfig != null && userConfig.name2ColumnLetter.isNotBlank()) ExcelUtils.columnLetterToIndex(userConfig.name2ColumnLetter) else name2ColIdx
                    val finalGradeColIdx = resolveColIndex(userConfig, userConfig?.startColumnLetter ?: "", userConfig?.gradeColumnIndex ?: -1, if (autoXlColIdx >= 0) autoXlColIdx else autoKtColIdx)
                    val finalRemarkColIdx = resolveColIndex(userConfig, userConfig?.remarkColumnLetter ?: "", userConfig?.remarkColumnIndex ?: -1, remarkColIdx)

                    // Data starts after the last vertically merged row of the header
                    var mergeLastRow = headerRowIdx
                    if (headerRowIdx >= 0) {
                        for (m in sheet.mergedRegions) {
                            if (m.firstRow == headerRowIdx && m.lastRow > mergeLastRow) {
                                mergeLastRow = m.lastRow
                            }
                        }
                    }
                    val startRow = if (userConfig != null) userConfig.startRow - 1
                        else if (headerRowIdx != -1) mergeLastRow + 1
                        else 0

                    val log = DetectionLog(
                        sheetName = sheetName,
                        headerRow = if (headerRowIdx != -1) headerRowIdx + 1 else null,
                        nameCol = if (finalNameColIdx != -1) ExcelUtils.indexToColumnLetter(finalNameColIdx) else if (finalName1ColIdx != -1) "${ExcelUtils.indexToColumnLetter(finalName1ColIdx)}+${ExcelUtils.indexToColumnLetter(finalName2ColIdx)}" else null,
                        nameSpan = detectedNameSpan,
                        ktCol = if (autoKtColIdx != -1) ExcelUtils.indexToColumnLetter(autoKtColIdx) else null,
                        xlCol = if (autoXlColIdx != -1) ExcelUtils.indexToColumnLetter(autoXlColIdx) else null,
                        remarkCol = if (finalRemarkColIdx != -1) ExcelUtils.indexToColumnLetter(finalRemarkColIdx) else null,
                        studentCount = 0,
                        rawHeader = rawHeaderContent
                    )

                    if (finalNameColIdx == -1 && finalName1ColIdx == -1) {
                        detectionLogs.add(log)
                        continue
                    }

                    val subject = userConfig?.subject ?: SubjectDetector.detect(sheetName)
                    val subjectBank = activeRemarks[subject]

                    var sheetStudentCount = 0
                    val samples = mutableListOf<String>()

                    for (debugRowIdx in startRow until minOf(startRow + 3, sheet.lastRowNum + 1)) {
                        val dRow = sheet.getRow(debugRowIdx) ?: continue
                        val rowLog = (0 until minOf(10, dRow.lastCellNum.toInt())).map { cIdx ->
                            "[$cIdx]=${ExcelUtils.getCellText(dRow, cIdx, evaluator)}"
                        }.joinToString(" | ")
                        samples.add("Dữ liệu thô dòng ${debugRowIdx + 1}: $rowLog")
                    }

                    for (rowIndex in startRow..sheet.lastRowNum) {
                        val row = sheet.getRow(rowIndex) ?: continue

                        val baseNameIdx = if (finalNameColIdx != -1) finalNameColIdx else if (finalName1ColIdx != -1) finalName1ColIdx else -1

                        val studentName = if (baseNameIdx != -1) {
                            (baseNameIdx until baseNameIdx + detectedNameSpan)
                                .map { ExcelUtils.getCellText(row, it, evaluator) }
                                .filter { it.isNotBlank() }
                                .joinToString(" ")
                                .trim()
                        } else ""

                        val isNameValid = studentName.length >= 2 &&
                                studentName.toDoubleOrNull() == null &&
                                !ExcelKeywords.SKIP_ROW_PATTERNS.containsMatchIn(ExcelUtils.norm(studentName))

                        if (!isNameValid) {
                            if (sheetStudentCount > 0 && rowIndex > startRow + sheetStudentCount + 20) break
                            continue
                        }

                        var grade = ""
                        var scoreVal = ""
                        if (finalGradeColIdx != -1) {
                            val cellVal = ExcelUtils.getCellText(row, finalGradeColIdx, evaluator)
                            scoreVal = cellVal
                            
                            // Thử normalize trước (nếu là chữ)
                            val normGrade = ExcelKeywords.normalizeGrade(cellVal)
                            if (normGrade.isNotEmpty()) {
                                grade = normGrade
                            } else {
                                // Nếu không phải chữ, thử parse số
                                val score = cellVal.toDoubleOrNull()
                                if (score != null) {
                                    grade = when {
                                        score >= 9 -> "T"
                                        score >= 5 -> "H"
                                        else -> "C"
                                    }
                                }
                            }
                        }

                        val remarkList = subjectBank?.get(grade)?.filter { it.isNotEmpty() }
                        val randomRemark = remarkList?.randomOrNull() ?: ""

                        val maxCols = (0..sheet.lastRowNum).maxOfOrNull { sheet.getRow(it)?.lastCellNum?.toInt() ?: 0 } ?: row.lastCellNum.toInt()
                        val cells = (0 until maxCols).map { ExcelUtils.getCellText(row, it, evaluator) }
                        allRows.add(StudentRow(rowIndex, sheetName, studentName, grade, randomRemark, rawCells = cells))

                        if (sheetStudentCount < 3) {
                            samples.add("Dòng ${rowIndex + 1}: $studentName | Điểm: ${if(scoreVal.isEmpty()) "?" else scoreVal} | XL: ${if(grade.isEmpty()) "?" else grade}")
                        }
                        sheetStudentCount++
                    }
                    detectionLogs.add(log.copy(studentCount = sheetStudentCount, samples = samples))
                }
                workbook.close()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi parse Excel", e)
            throw e
        }
        Pair(allRows, detectionLogs)
    }

    suspend fun getSheetNames(uri: Uri): List<String> = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri).use { inputStream ->
                val workbook = WorkbookFactory.create(inputStream)
                val names = (0 until workbook.numberOfSheets).map { workbook.getSheetName(it) }
                workbook.close()
                names
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getFilePreview(uri: Uri, fileName: String): FilePreview = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri).use { inputStream ->
                val workbook = WorkbookFactory.create(inputStream)
                val sheets = (0 until workbook.numberOfSheets).map { i ->
                    val sheet = workbook.getSheetAt(i)
                    SheetInfo(
                        name = sheet.sheetName,
                        rowCount = sheet.lastRowNum + 1,
                        columnCount = if (sheet.getRow(0) != null) sheet.getRow(0).lastCellNum.toInt() else 0
                    )
                }
                val totalRows = sheets.sumOf { it.rowCount }
                workbook.close()
                FilePreview(fileName, sheets.size, totalRows, sheets)
            }
        } catch (e: Exception) {
            FilePreview(fileName, 0, 0, emptyList())
        }
    }
}
