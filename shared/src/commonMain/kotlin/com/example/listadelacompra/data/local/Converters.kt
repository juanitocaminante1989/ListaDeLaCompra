package com.example.listadelacompra.data.local

import androidx.room.TypeConverter
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.MealType

/**
 * Room type converters: enums are stored by their name, so renaming an enum value breaks the
 * saved data.
 */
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
