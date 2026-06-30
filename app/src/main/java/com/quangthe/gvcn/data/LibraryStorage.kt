package com.quangthe.gvcn.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LibraryStorage(private val context: Context) {

    suspend fun saveLibraryLocally(name: String, library: RemarksLibraryJson) = withContext(Dispatchers.IO) {
        val json = AppMoshi.instance.adapter(RemarksLibraryJson::class.java).toJson(library)
        val dir = File(context.filesDir, "libraries")
        dir.mkdirs()
        File(dir, "$name.json").writeText(json)
    }

    suspend fun saveCurrentState(library: RemarksLibraryJson) = withContext(Dispatchers.IO) {
        val json = AppMoshi.instance.adapter(RemarksLibraryJson::class.java).toJson(library)
        File(context.filesDir, "last_used_library.json").writeText(json)
    }

    suspend fun loadLastUsedLibrary(): RemarksLibraryJson? = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, "last_used_library.json")
        if (!file.exists()) return@withContext null
        try {
            AppMoshi.instance.adapter(RemarksLibraryJson::class.java).fromJson(file.readText())
        } catch (_: Exception) { null }
    }

    suspend fun loadLibraryLocally(name: String): RemarksLibraryJson? = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, "libraries/$name.json")
        if (!file.exists()) return@withContext null
        try {
            AppMoshi.instance.adapter(RemarksLibraryJson::class.java).fromJson(file.readText())
        } catch (_: Exception) { null }
    }

    suspend fun getSavedLibraryNames(): List<String> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "libraries")
        if (!dir.exists()) return@withContext emptyList()
        dir.listFiles()?.filter { it.extension == "json" }?.map { it.nameWithoutExtension } ?: emptyList()
    }

    suspend fun deleteLibraryLocally(name: String) = withContext(Dispatchers.IO) {
        File(context.filesDir, "libraries/$name.json").delete()
    }

    suspend fun loadSession(): SessionJson? = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, "current_session.json")
        if (!file.exists()) return@withContext null
        try {
            AppMoshi.instance.adapter(SessionJson::class.java).fromJson(file.readText())
        } catch (_: Exception) { null }
    }

    fun hasSession(): Boolean = File(context.filesDir, "current_session.json").exists()

    suspend fun saveSession(session: SessionJson) = withContext(Dispatchers.IO) {
        val json = AppMoshi.instance.adapter(SessionJson::class.java).toJson(session)
        File(context.filesDir, "current_session.json").writeText(json)
    }

    suspend fun saveNlpcGrades(session: NlpcGradeSessionJson) = withContext(Dispatchers.IO) {
        val json = AppMoshi.instance.adapter(NlpcGradeSessionJson::class.java).toJson(session)
        File(context.filesDir, "nlpc_grades.json").writeText(json)
    }

    suspend fun loadNlpcGrades(): NlpcGradeSessionJson? = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, "nlpc_grades.json")
        if (!file.exists()) return@withContext null
        try {
            AppMoshi.instance.adapter(NlpcGradeSessionJson::class.java).fromJson(file.readText())
        } catch (_: Exception) { null }
    }

    suspend fun deleteNlpcGrades() = withContext(Dispatchers.IO) {
        File(context.filesDir, "nlpc_grades.json").delete()
    }

    fun hasNlpcGrades(): Boolean = File(context.filesDir, "nlpc_grades.json").exists()
}
