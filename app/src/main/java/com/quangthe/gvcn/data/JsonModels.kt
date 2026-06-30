package com.quangthe.gvcn.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

object AppMoshi {
    val instance = com.squareup.moshi.Moshi.Builder().build()
}

@JsonClass(generateAdapter = true)
data class RemarksLibraryJson(
    val libraryName: String = "",
    val classes: Map<String, Map<String, Map<String, Map<String, String>>>> = emptyMap(),
    val activeClass: String = "",
    val activeSemester: String = ""
)

@JsonClass(generateAdapter = true)
data class SessionJson(
    @Json(name = "selectedFileName") val selectedFileName: String = "",
    @Json(name = "inputUri") val inputUri: String = "",
    @Json(name = "tableRows") val tableRows: List<StudentRowJson> = emptyList(),
    @Json(name = "sheetNames") val sheetNames: List<String> = emptyList(),
    @Json(name = "sheetMapping") val sheetMapping: Map<String, SheetConfigJson> = emptyMap(),
    @Json(name = "sheetHeaders") val sheetHeaders: Map<String, SheetHeadersJson> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class StudentRowJson(
    @Json(name = "rowIndex") val rowIndex: Int,
    @Json(name = "sheetName") val sheetName: String,
    @Json(name = "studentName") val studentName: String,
    val grade: String = "",
    val remark: String = "",
    @Json(name = "rawCells") val rawCells: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SheetConfigJson(
    val subject: String = "",
    @Json(name = "startRow") val startRow: Int = 0,
    @Json(name = "startColumnLetter") val startColumnLetter: String = "",
    @Json(name = "remarkColumnLetter") val remarkColumnLetter: String = "",
    @Json(name = "nameColumnLetter") val nameColumnLetter: String = "",
    @Json(name = "name2ColumnLetter") val name2ColumnLetter: String = "",
    @Json(name = "nameColumnIndex") val nameColumnIndex: Int = -1,
    @Json(name = "scoreColumnIndex") val scoreColumnIndex: Int = -1,
    @Json(name = "gradeColumnIndex") val gradeColumnIndex: Int = -1,
    @Json(name = "remarkColumnIndex") val remarkColumnIndex: Int = -1
)

@JsonClass(generateAdapter = true)
data class SheetHeadersJson(
    @Json(name = "sheetName") val sheetName: String = "",
    @Json(name = "headerRow") val headerRow: Int = 0,
    val columns: List<ColumnHeaderJson> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ColumnHeaderJson(
    val index: Int,
    val letter: String,
    val text: String
)

@JsonClass(generateAdapter = true)
data class NlpcGradeSessionJson(
    @Json(name = "sourceFileName") val sourceFileName: String = "",
    @Json(name = "sheetName") val sheetName: String = "",
    @Json(name = "sessionName") val sessionName: String = "",
    val students: List<NlpcStudentJson> = emptyList()
)

@JsonClass(generateAdapter = true)
data class NlpcStudentJson(
    val name: String,
    @Json(name = "minGrade") val minGrade: String = "",
    val grades: Map<String, String> = emptyMap()
)
