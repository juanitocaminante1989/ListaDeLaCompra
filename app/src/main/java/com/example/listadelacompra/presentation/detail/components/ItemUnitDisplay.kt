package com.example.listadelacompra.presentation.detail.components

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.example.listadelacompra.R
import com.example.listadelacompra.domain.model.ItemUnit

@StringRes
fun ItemUnit.labelRes(): Int = when (this) {
    ItemUnit.UNITS -> R.string.unit_units_label
    ItemUnit.GRAMS -> R.string.unit_grams_label
    ItemUnit.KILOGRAMS -> R.string.unit_kilograms_label
    ItemUnit.PACKS -> R.string.unit_packs_label
}

@PluralsRes
fun ItemUnit.quantityPluralsRes(): Int = when (this) {
    ItemUnit.UNITS -> R.plurals.unit_units_quantity
    ItemUnit.GRAMS -> R.plurals.unit_grams_quantity
    ItemUnit.KILOGRAMS -> R.plurals.unit_kilograms_quantity
    ItemUnit.PACKS -> R.plurals.unit_packs_quantity
}
