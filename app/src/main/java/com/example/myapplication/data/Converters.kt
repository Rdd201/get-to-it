package com.example.myapplication.data

import androidx.room.TypeConverter
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun fromRepeatKind(value: RepeatKind): String = value.name

    @TypeConverter
    fun toRepeatKind(value: String): RepeatKind = RepeatKind.valueOf(value)
}
