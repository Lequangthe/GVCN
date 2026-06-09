package com.quangthe.gvcn.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.WorkbookFactory
import java.io.File
import java.io.FileOutputStream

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

    suspend fun saveToDownloads(
        inputUri: Uri,
        fileName: String,
        sheetConfigs: Map<String, SheetConfig>,
        studentRows: List<StudentRow>
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, if (fileName.endsWith(".xls")) "application/vnd.ms-excel" else "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
            }

            val externalUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Downloads.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Files.getContentUri("external")
            }

            val mediaStoreUri = resolver.insert(externalUri, contentValues)
                ?: return@withContext Result.failure(Exception("Could not create MediaStore entry"))

            resolver.openOutputStream(mediaStoreUri).use { outputStream ->
                if (outputStream == null) return@withContext Result.failure(Exception("Could not open output stream"))

                context.contentResolver.openInputStream(inputUri).use { inputStream ->
                    val workbook = WorkbookFactory.create(inputStream)
                    val rowsBySheet = studentRows.groupBy { it.sheetName }

                    rowsBySheet.forEach { (sheetName, rows) ->
                        val sheet = workbook.getSheet(sheetName) ?: return@forEach
                        rows.forEach { studentRow ->
                            writeStudentRow(sheet, studentRow)
                        }
                    }
                    workbook.write(outputStream)

                    val tempFile = File(context.cacheDir, "shared/$fileName")
                    tempFile.parentFile?.mkdirs()
                    FileOutputStream(tempFile).use { fos ->
                        workbook.write(fos)
                    }

                    workbook.close()

                    val shareUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        tempFile
                    )
                    tempFile.deleteOnExit()
                    Result.success(shareUri)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi lưu file", e)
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
                    val sheet = workbook.getSheet(sheetName) ?: return@forEach
                    val subject = config.subject

                    val startRowIndex = config.startRow - 1
                    val targetColumnIndex = ExcelUtils.columnLetterToIndex(config.startColumnLetter)
                    val nhanXetColumnIndex = ExcelUtils.columnLetterToIndex(config.remarkColumnLetter)

                    val subjectBank = activeRemarks[subject]

                    for (rowIndex in startRowIndex..sheet.lastRowNum) {
                        val row = sheet.getRow(rowIndex) ?: continue
                        val targetCell = row.getCell(targetColumnIndex) ?: continue

                        val grade = when (targetCell.cellType) {
                            CellType.STRING -> targetCell.stringCellValue.trim().uppercase()
                            CellType.NUMERIC -> {
                                val value = targetCell.numericCellValue
                                when {
                                    value >= 9 -> "T"
                                    value >= 5 -> "H"
                                    else -> "C"
                                }
                            }
                            else -> ""
                        }

                        if (grade.isEmpty() && rowIndex > startRowIndex + 5) break
                        if (grade.isEmpty()) continue

                        val remarkList = subjectBank?.get(grade)?.filter { it.isNotEmpty() }

                        if (!remarkList.isNullOrEmpty()) {
                            val randomRemark = remarkList.random()
                            val remarkCell = row.getCell(nhanXetColumnIndex) ?: row.createCell(nhanXetColumnIndex)
                            remarkCell.setCellValue(randomRemark)
                        }
                    }
                }

                context.contentResolver.openOutputStream(outputUri)?.use { outputStream ->
                    workbook.write(outputStream)
                }
                workbook.close()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi xử lý file", e)
            Result.failure(e)
        }
    }
}
