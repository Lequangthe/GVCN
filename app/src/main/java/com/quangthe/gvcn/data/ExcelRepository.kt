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

    suspend fun processExcelFile(
        inputUri: Uri,
        outputUri: Uri,
        sheetConfigs: Map<String, SheetConfig>,
        activeRemarks: Map<String, Map<String, List<String>>>,
        teacherName: String = ""
    ) = writer.processExcelFile(inputUri, outputUri, sheetConfigs, activeRemarks, teacherName)

    suspend fun saveLibraryLocally(name: String, library: RemarksLibraryJson) = storage.saveLibraryLocally(name, library)
    suspend fun saveCurrentState(library: RemarksLibraryJson) = storage.saveCurrentState(library)
    suspend fun loadLastUsedLibrary(): RemarksLibraryJson? = storage.loadLastUsedLibrary()
    suspend fun loadLibraryLocally(name: String): RemarksLibraryJson? = storage.loadLibraryLocally(name)
    suspend fun getSavedLibraryNames(): List<String> = storage.getSavedLibraryNames()
    suspend fun deleteLibraryLocally(name: String) = storage.deleteLibraryLocally(name)

    fun getSampleBank() = sampleBank.getSampleBank()

    suspend fun loadSession(): SessionJson? = storage.loadSession()
    fun hasSession(): Boolean = storage.hasSession()
    suspend fun saveSession(session: SessionJson) = storage.saveSession(session)

    suspend fun saveNlpcGrades(session: NlpcGradeSessionJson) = storage.saveNlpcGrades(session)
    suspend fun loadNlpcGrades(): NlpcGradeSessionJson? = storage.loadNlpcGrades()
    fun hasNlpcGrades(): Boolean = storage.hasNlpcGrades()
    suspend fun deleteNlpcGrades() = storage.deleteNlpcGrades()
}
