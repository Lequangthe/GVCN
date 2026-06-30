package com.quangthe.gvcn.data

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.WorkbookFactory

class ExcelWriter(private val context: Context) {

    companion object {
        private const val TAG = "ExcelWriter"
    }

    private fun writeStudentRow(sheet: org.apache.poi.ss.usermodel.Sheet, studentRow: StudentRow) {
        val row = sheet.getRow(studentRow.rowIndex) ?: sheet.createRow(studentRow.rowIndex)
        studentRow.rawCells.forEachIndexed { colIdx, cellValue ->
            val cell = row.getCell(colIdx) ?: row.createCell(colIdx)
            val num = cellValue.toDoubleOrNull()
            if (num != null) cell.setCellValue(num) else cell.setCellValue(cellValue)
        }
    }

    suspend fun saveExcelWithRemarks(
        inputUri: Uri,
        outputUri: Uri,
        sheetConfigs: Map<String, SheetConfig>,
        studentRows: List<StudentRow>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(inputUri).use { inputStream ->
                val workbook = WorkbookFactory.create(inputStream)

                val rowsBySheet = studentRows.groupBy { it.sheetName }

                rowsBySheet.forEach { (sheetName, rows) ->
                    val sheet = workbook.getSheet(sheetName) ?: return@forEach
                    rows.forEach { studentRow ->
                        writeStudentRow(sheet, studentRow)
                    }
                }

                context.contentResolver.openOutputStream(outputUri)?.use { outputStream ->
                    workbook.write(outputStream)
                }
                workbook.close()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi ghi Excel", e)
            Result.failure(e)
        }
    }

    suspend fun processExcelFile(
        inputUri: Uri,
        outputUri: Uri,
        sheetConfigs: Map<String, SheetConfig>,
        activeRemarks: Map<String, Map<String, List<String>>>,
        teacherName: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            
            context.contentResolver.openInputStream(inputUri).use { inputStream ->
                val workbook = WorkbookFactory.create(inputStream)

                sheetConfigs.forEach { (sheetName, config) ->
                    
                    val sheet = workbook.getSheet(sheetName)
                    if (sheet == null) {
                        return@forEach
                    }
                    
                    val subject = config.subject

                    val startRowIndex = config.startRow - 1
                    val targetColumnIndex = ExcelUtils.columnLetterToIndex(config.startColumnLetter)
                    val nhanXetColumnIndex = ExcelUtils.columnLetterToIndex(config.remarkColumnLetter)
                    
                    val subjectBank = activeRemarks[subject]
                    
                    var processedRows = 0
                    var skippedRows = 0
                    var noRemarkRows = 0

                    for (rowIndex in startRowIndex..sheet.lastRowNum) {
                        val row = sheet.getRow(rowIndex)
                        if (row == null) {
                            skippedRows++
                            continue
                        }
                        
                        val targetCell = row.getCell(targetColumnIndex)
                        if (targetCell == null) {
                            skippedRows++
                            continue
                        }

                        // Đọc giá trị từ ô (điểm hoặc xếp loại)
                        val grade = when (targetCell.cellType) {
                            CellType.STRING -> {
                                val value = targetCell.stringCellValue.trim()
                                val norm = ExcelKeywords.normalizeGrade(value)
                                norm
                            }
                            CellType.NUMERIC -> {
                                val value = targetCell.numericCellValue
                                val gradeValue = when {
                                    value >= 9 -> "T"
                                    value >= 5 -> "H"
                                    else -> "C"
                                }
                                gradeValue
                            }
                            CellType.FORMULA -> {
                                val value = try {
                                    targetCell.numericCellValue
                                } catch (e: Exception) {
                                    null
                                }
                                if (value != null) {
                                    val gv = when {
                                        value >= 9 -> "T"
                                        value >= 5 -> "H"
                                        else -> "C"
                                    }
                                    gv
                                } else {
                                    val sv = try { targetCell.stringCellValue } catch(e: Exception) { "" }
                                    val gv = ExcelKeywords.normalizeGrade(sv)
                                    gv
                                }
                            }
                            else -> {
                                ""
                            }
                        }

                        // Điều kiện dừng
                        if (grade.isEmpty() && rowIndex > startRowIndex + 5) {
                            break
                        }
                        
                        if (grade.isEmpty()) {
                            skippedRows++
                            continue
                        }

                        // Lấy danh sách nhận xét cho grade này
                        val remarkList = subjectBank?.get(grade)?.filter { it.isNotEmpty() }

                        if (!remarkList.isNullOrEmpty()) {
                            val randomRemark = remarkList.random()
                            
                            val remarkCell = row.getCell(nhanXetColumnIndex)
                            if (remarkCell == null) {
                                val newCell = row.createCell(nhanXetColumnIndex)
                                newCell.setCellValue(randomRemark)
                            } else {
                                remarkCell.setCellValue(randomRemark)
                            }
                            processedRows++
                        } else {
                            noRemarkRows++
                        }
                    }
                    
                }

                // Ghi workbook
                context.contentResolver.openOutputStream(outputUri)?.use { outputStream ->
                    workbook.write(outputStream)
                } ?: Log.e(TAG, "Could not open output stream for writing")
                
                workbook.close()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi xử lý file", e)
            Result.failure(e)
        }
    }
}
