package com.quangthe.gvcn.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LibraryStorage(private val context: Context) {

    companion object {
        private const val TAG = "LibraryStorage"
    }

    suspend fun saveLibraryLocally(name: String, json: String) = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "libraries")
            if (!dir.exists()) dir.mkdirs()
            File(dir, "$name.json").writeText(json)
            File(context.filesDir, "last_used_library.json").writeText(json)
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi lưu thư viện", e)
        }
    }

    suspend fun saveCurrentState(json: String) = withContext(Dispatchers.IO) {
        try {
            File(context.filesDir, "last_used_library.json").writeText(json)
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi lưu trạng thái", e)
        }
    }

    suspend fun loadLastUsedLibrary(): String? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.filesDir, "last_used_library.json")
            if (file.exists()) file.readText() else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun loadLibraryLocally(name: String): String? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.filesDir, "libraries/$name.json")
            if (file.exists()) file.readText() else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getSavedLibraryNames(): List<String> = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "libraries")
            if (!dir.exists()) return@withContext emptyList()
            dir.listFiles()?.filter { it.extension == "json" }?.map { it.nameWithoutExtension } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun deleteLibraryLocally(name: String) = withContext(Dispatchers.IO) {
        try {
            val file = File(context.filesDir, "libraries/$name.json")
            if (file.exists()) file.delete()
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi xoá thư viện", e)
        }
    }

    suspend fun saveSession(json: String) = withContext(Dispatchers.IO) {
        try {
            File(context.filesDir, "current_session.json").writeText(json)
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi lưu phiên", e)
        }
    }

    suspend fun loadSession(): String? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.filesDir, "current_session.json")
            if (file.exists()) file.readText() else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteSession() = withContext(Dispatchers.IO) {
        try {
            File(context.filesDir, "current_session.json").delete()
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi xoá phiên", e)
        }
    }

    fun hasSession(): Boolean = File(context.filesDir, "current_session.json").exists()
}
