package com.example.listadelacompra.presentation.detail.components

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource

fun ItemUnit.labelRes(): StringResource = when (this) {
    ItemUnit.UNITS -> Res.string.unit_units_label
    ItemUnit.GRAMS -> Res.string.unit_grams_label
    ItemUnit.KILOGRAMS -> Res.string.unit_kilograms_label
    ItemUnit.PACKS -> Res.string.unit_packs_label
}

fun ItemUnit.quantityPluralsRes(): PluralStringResource = when (this) {
    ItemUnit.UNITS -> Res.plurals.unit_units_quantity
    ItemUnit.GRAMS -> Res.plurals.unit_grams_quantity
    ItemUnit.KILOGRAMS -> Res.plurals.unit_kilograms_quantity
    ItemUnit.PACKS -> Res.plurals.unit_packs_quantity
}
