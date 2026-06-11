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
                    Log.d(TAG, "Processing sheet: $sheetName with ${rows.size} rows")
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
            Log.d(TAG, "=== BẮT ĐẦU XỬ LÝ FILE EXCEL ===")
            Log.d(TAG, "Input URI: $inputUri")
            Log.d(TAG, "Output URI: $outputUri")
            Log.d(TAG, "Sheet configs: $sheetConfigs")
            Log.d(TAG, "Active remarks keys: ${activeRemarks.keys}")
            
            context.contentResolver.openInputStream(inputUri).use { inputStream ->
                val workbook = WorkbookFactory.create(inputStream)
                Log.d(TAG, "Workbook created successfully. Number of sheets: ${workbook.numberOfSheets}")

                sheetConfigs.forEach { (sheetName, config) ->
                    Log.d(TAG, "--- Xử lý sheet: $sheetName ---")
                    Log.d(TAG, "Config: subject=${config.subject}, startRow=${config.startRow}, startColumn=${config.startColumnLetter}, remarkColumn=${config.remarkColumnLetter}")
                    
                    val sheet = workbook.getSheet(sheetName)
                    if (sheet == null) {
                        Log.w(TAG, "Sheet '$sheetName' not found in workbook!")
                        return@forEach
                    }
                    
                    Log.d(TAG, "Sheet found. Last row num: ${sheet.lastRowNum}")
                    
                    val subject = config.subject
                    Log.d(TAG, "Subject: $subject")

                    val startRowIndex = config.startRow - 1
                    val targetColumnIndex = ExcelUtils.columnLetterToIndex(config.startColumnLetter)
                    val nhanXetColumnIndex = ExcelUtils.columnLetterToIndex(config.remarkColumnLetter)
                    
                    Log.d(TAG, "Start row index: $startRowIndex")
                    Log.d(TAG, "Target column index (điểm/xếp loại): $targetColumnIndex")
                    Log.d(TAG, "Nhận xét column index: $nhanXetColumnIndex")

                    val subjectBank = activeRemarks[subject]
                    Log.d(TAG, "Subject bank for '$subject': ${if (subjectBank == null) "null" else "has ${subjectBank.size} grade types: ${subjectBank.keys}"}")
                    
                    var processedRows = 0
                    var skippedRows = 0
                    var noRemarkRows = 0

                    for (rowIndex in startRowIndex..sheet.lastRowNum) {
                        val row = sheet.getRow(rowIndex)
                        if (row == null) {
                            Log.v(TAG, "Row $rowIndex is null, skipping")
                            skippedRows++
                            continue
                        }
                        
                        val targetCell = row.getCell(targetColumnIndex)
                        if (targetCell == null) {
                            Log.v(TAG, "Row $rowIndex: Target cell at column $targetColumnIndex is null, skipping")
                            skippedRows++
                            continue
                        }

                        // Đọc giá trị từ ô (điểm hoặc xếp loại)
                        val grade = when (targetCell.cellType) {
                            CellType.STRING -> {
                                val value = targetCell.stringCellValue.trim()
                                val norm = ExcelKeywords.normalizeGrade(value)
                                Log.d(TAG, "Row $rowIndex: Cell type STRING, value: '$value', normalized: '$norm'")
                                norm
                            }
                            CellType.NUMERIC -> {
                                val value = targetCell.numericCellValue
                                val gradeValue = when {
                                    value >= 9 -> "T"
                                    value >= 5 -> "H"
                                    else -> "C"
                                }
                                Log.d(TAG, "Row $rowIndex: Cell type NUMERIC, value: $value, converted to grade: '$gradeValue'")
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
                                    Log.d(TAG, "Row $rowIndex: Cell type FORMULA (Numeric), value: $value, grade: '$gv'")
                                    gv
                                } else {
                                    val sv = try { targetCell.stringCellValue } catch(e: Exception) { "" }
                                    val gv = ExcelKeywords.normalizeGrade(sv)
                                    Log.d(TAG, "Row $rowIndex: Cell type FORMULA (String), value: '$sv', grade: '$gv'")
                                    gv
                                }
                            }
                            else -> {
                                Log.w(TAG, "Row $rowIndex: Unknown cell type ${targetCell.cellType}, value: ${targetCell.toString()}")
                                ""
                            }
                        }

                        // Điều kiện dừng
                        if (grade.isEmpty() && rowIndex > startRowIndex + 5) {
                            Log.d(TAG, "Row $rowIndex: Empty grade and beyond startRow+5, stopping loop")
                            break
                        }
                        
                        if (grade.isEmpty()) {
                            Log.v(TAG, "Row $rowIndex: Grade is empty, skipping")
                            skippedRows++
                            continue
                        }

                        // Lấy danh sách nhận xét cho grade này
                        val remarkList = subjectBank?.get(grade)?.filter { it.isNotEmpty() }
                        Log.d(TAG, "Row $rowIndex: Grade='$grade', Remark list found: ${if (remarkList.isNullOrEmpty()) "EMPTY or NULL" else "${remarkList.size} items: $remarkList"}")

                        if (!remarkList.isNullOrEmpty()) {
                            val randomRemark = remarkList.random()
                            Log.d(TAG, "Row $rowIndex: ✅ Writing remark: '$randomRemark'")
                            
                            val remarkCell = row.getCell(nhanXetColumnIndex)
                            if (remarkCell == null) {
                                Log.d(TAG, "Row $rowIndex: Creating new cell for remark at column $nhanXetColumnIndex")
                                val newCell = row.createCell(nhanXetColumnIndex)
                                newCell.setCellValue(randomRemark)
                            } else {
                                Log.d(TAG, "Row $rowIndex: Updating existing remark cell")
                                remarkCell.setCellValue(randomRemark)
                            }
                            processedRows++
                        } else {
                            Log.w(TAG, "Row $rowIndex: ❌ No remark found for grade '$grade' in subject '$subject'")
                            Log.w(TAG, "Available grades in subject bank: ${subjectBank?.keys ?: "null"}")
                            noRemarkRows++
                        }
                    }
                    
                    Log.d(TAG, "=== Sheet '$sheetName' summary ===")
                    Log.d(TAG, "Processed rows (added remarks): $processedRows")
                    Log.d(TAG, "Skipped rows: $skippedRows")
                    Log.d(TAG, "Rows without remark: $noRemarkRows")
                    Log.d(TAG, "Total rows checked: ${processedRows + skippedRows + noRemarkRows}")
                }

                // Ghi workbook
                context.contentResolver.openOutputStream(outputUri)?.use { outputStream ->
                    workbook.write(outputStream)
                    Log.d(TAG, "Workbook written successfully to output URI")
                } ?: Log.e(TAG, "Could not open output stream for writing")
                
                workbook.close()
                Log.d(TAG, "=== KẾT THÚC XỬ LÝ FILE EXCEL ===")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi xử lý file", e)
            Result.failure(e)
        }
    }
}
