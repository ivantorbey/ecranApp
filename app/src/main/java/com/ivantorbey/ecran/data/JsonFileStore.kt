package com.ivantorbey.ecran.data

import android.util.Log
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File

/** Small JSON file used as an offline cache: last good data, read back at start-up. */
class JsonFileStore<T>(
    private val file: File,
    private val serializer: KSerializer<T>,
) {
    fun read(): T? = try {
        if (file.exists()) json.decodeFromString(serializer, file.readText()) else null
    } catch (e: Exception) {
        Log.w("JsonFileStore", "Unreadable cache ${file.name}", e)
        null
    }

    fun write(value: T) {
        try {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.part")
            tmp.writeText(json.encodeToString(serializer, value))
            tmp.renameTo(file)
        } catch (e: Exception) {
            Log.w("JsonFileStore", "Cannot write cache ${file.name}", e)
        }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
