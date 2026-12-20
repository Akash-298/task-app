package com.example.todo.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromPriority(value: Priority?): String? = value?.name
    @TypeConverter
    fun toPriority(value: String?): Priority = value?.let { Priority.valueOf(it) } ?: Priority.MEDIUM

    @TypeConverter
    fun fromRecurrence(value: RecurrenceType?): String? = value?.name
    @TypeConverter
    fun toRecurrence(value: String?): RecurrenceType = value?.let { RecurrenceType.valueOf(it) } ?: RecurrenceType.NONE
}
