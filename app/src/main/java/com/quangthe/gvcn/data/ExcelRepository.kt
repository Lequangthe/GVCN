package com.quangthe.gvcn.data

import android.content.Context
import android.net.Uri

class ExcelRepository(context: Context) {

    val parser = ExcelParser(context)
    val writer = ExcelWriter(context)
    val storage = LibraryStorage(context)
    val sampleBank = SampleBank

    suspend fun parseExcelForPreview(
        uri: Uri,
        sheetConfigs: Map<String, SheetConfig>,
        activeRemarks: Map<String, Map<String, List<String>>>
    ) = parser.parseExcelForPreview(uri, sheetConfigs, activeRemarks)

    suspend fun extractHeaders(uri: Uri) = parser.extractHeaders(uri)

    suspend fun getSheetNames(uri: Uri) = parser.getSheetNames(uri)

    suspend fun saveExcelWithRemarks(
        inputUri: Uri,
        outputUri: Uri,
        sheetConfigs: Map<String, SheetConfig>,
        studentRows: List<StudentRow>
    ) = writer.saveExcelWithRemarks(inputUri, outputUri, sheetConfigs, studentRows)

    suspend fun saveToDownloads(
        inputUri: Uri,
        fileName: String,
        sheetConfigs: Map<String, SheetConfig>,
        studentRows: List<StudentRow>
    ) = writer.saveToDownloads(inputUri, fileName, sheetConfigs, studentRows)

    suspend fun processExcelFile(
        inputUri: Uri,
        outputUri: Uri,
        sheetConfigs: Map<String, SheetConfig>,
        activeRemarks: Map<String, Map<String, List<String>>>,
        teacherName: String = ""
    ) = writer.processExcelFile(inputUri, outputUri, sheetConfigs, activeRemarks, teacherName)

    suspend fun saveLibraryLocally(name: String, json: String) = storage.saveLibraryLocally(name, json)
    suspend fun saveCurrentState(json: String) = storage.saveCurrentState(json)
    suspend fun loadLastUsedLibrary(): String? = storage.loadLastUsedLibrary()
    suspend fun loadLibraryLocally(name: String): String? = storage.loadLibraryLocally(name)
    suspend fun getSavedLibraryNames(): List<String> = storage.getSavedLibraryNames()
    suspend fun deleteLibraryLocally(name: String) = storage.deleteLibraryLocally(name)

    fun getSampleBank() = sampleBank.getSampleBank()

    suspend fun saveSession(json: String) = storage.saveSession(json)
    suspend fun loadSession(): String? = storage.loadSession()
    suspend fun deleteSession() = storage.deleteSession()
    fun hasSession(): Boolean = storage.hasSession()
}
