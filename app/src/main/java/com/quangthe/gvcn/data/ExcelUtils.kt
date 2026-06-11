package com.quangthe.gvcn.data

import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.FormulaEvaluator

object ExcelUtils {

    fun norm(s: String): String = s.trim().lowercase()
        .replace("_", " ")
        .replace(Regex("[\\n\\r\\t]+"), " ")
        .replace(Regex("\\s+"), " ")

    fun columnLetterToIndex(letter: String): Int {
        var result = 0
        val upperLetter = letter.uppercase()
        for (i in upperLetter.indices) {
            result *= 26
            result += upperLetter[i] - 'A' + 1
        }
        return result - 1
    }

    fun indexToColumnLetter(index: Int): String {
        if (index < 0) return ""
        var temp = index
        val sb = StringBuilder()
        while (temp >= 0) {
            sb.append(('A' + (temp % 26)).toChar())
            temp = (temp / 26) - 1
        }
        return sb.reverse().toString()
    }

    fun getCellText(row: org.apache.poi.ss.usermodel.Row?, colIdx: Int, evaluator: FormulaEvaluator): String {
        val cell = row?.getCell(colIdx, org.apache.poi.ss.usermodel.Row.MissingCellPolicy.RETURN_BLANK_AS_NULL)
            ?: return ""
        return try {
            val cellValue = evaluator.evaluate(cell) ?: return ""
            when (cellValue.cellType) {
                CellType.STRING -> cellValue.stringValue.trim()
                CellType.NUMERIC -> {
                    val value = cellValue.numberValue
                    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
                }
                CellType.BOOLEAN -> if (cellValue.booleanValue) "T" else "C"
                else -> ""
            }
        } catch (e: Exception) {
            when (cell.cellType) {
                CellType.STRING -> cell.stringCellValue.trim()
                CellType.NUMERIC -> {
                    val value = cell.numericCellValue
                    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
                }
                else -> ""
            }
        }
    }
}
