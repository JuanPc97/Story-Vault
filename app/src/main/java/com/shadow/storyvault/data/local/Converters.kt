package com.shadow.storyvault.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromStringList(value: List<String>): String = value.joinToString(SEPARATOR)

    @TypeConverter
    fun toStringList(value: String): List<String> =
        if (value.isBlank()) emptyList() else value.split(SEPARATOR).filter { it.isNotBlank() }

    companion object {
        const val SEPARATOR = ","

        fun encodeTypes(ids: List<String>): String = ids.joinToString(SEPARATOR)

        fun decodeTypes(raw: String): List<String> =
            if (raw.isBlank()) emptyList() else raw.split(SEPARATOR).filter { it.isNotBlank() }
    }
}
