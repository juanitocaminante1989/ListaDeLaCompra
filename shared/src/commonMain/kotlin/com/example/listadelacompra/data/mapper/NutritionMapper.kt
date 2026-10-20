package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.NutritionColumns
import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.model.NutritionProduct

/** The linked product these columns keep; null when the item isn't linked. */
fun NutritionColumns.toDomain(): NutritionProduct? {
    val code = offCode ?: return null
    return NutritionProduct(
        code = code,
        name = offName.orEmpty(),
        brand = offBrand,
        nutrition = NutritionFacts(energyKcal, fat, saturatedFat, carbohydrates, sugars, fiber, proteins, salt)
    )
}

/** The columns that link an item to this product. */
fun NutritionProduct.toColumns() = NutritionColumns(
    offCode = code,
    offName = name,
    offBrand = brand,
    energyKcal = nutrition.energyKcal,
    fat = nutrition.fat,
    saturatedFat = nutrition.saturatedFat,
    carbohydrates = nutrition.carbohydrates,
    sugars = nutrition.sugars,
    fiber = nutrition.fiber,
    proteins = nutrition.proteins,
    salt = nutrition.salt
)
