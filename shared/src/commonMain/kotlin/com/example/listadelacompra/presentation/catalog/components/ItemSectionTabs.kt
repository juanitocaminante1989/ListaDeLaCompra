package com.example.listadelacompra.presentation.catalog.components

import androidx.compose.runtime.Composable
import com.example.listadelacompra.presentation.catalog.CatalogTab
import com.example.listadelacompra.presentation.catalog.ItemSections
import com.example.listadelacompra.presentation.common.SegmentedTabs
import org.jetbrains.compose.resources.stringResource

/** Tabs to switch between the sections of the items tab: items, categories and supermarkets. */
@Composable
fun ItemSectionTabs(current: CatalogTab, onSelect: (CatalogTab) -> Unit) {
    SegmentedTabs(
        labels = ItemSections.map { stringResource(it.label) },
        selectedIndex = ItemSections.indexOf(current),
        onSelect = { onSelect(ItemSections[it]) }
    )
}
