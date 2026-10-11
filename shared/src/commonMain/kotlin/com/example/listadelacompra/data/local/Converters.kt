package com.example.listadelacompra.data.local

import androidx.room.TypeConverter
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.MealType

class Converters {
    @TypeConverter
    fun fromItemUnit(unit: ItemUnit): String = unit.name

    @TypeConverter
    fun toItemUnit(value: String): ItemUnit = ItemUnit.valueOf(value)

    @TypeConverter
    fun fromMealType(meal: MealType): String = meal.name

    @TypeConverter
    fun toMealType(value: String): MealType = MealType.valueOf(value)
}
