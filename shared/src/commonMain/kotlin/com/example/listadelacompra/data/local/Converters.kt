package com.example.listadelacompra.data.local

import androidx.room.TypeConverter
import com.example.listadelacompra.domain.model.ItemUnit

class Converters {
    @TypeConverter
    fun fromItemUnit(unit: ItemUnit): String = unit.name

    @TypeConverter
    fun toItemUnit(value: String): ItemUnit = ItemUnit.valueOf(value)
}
