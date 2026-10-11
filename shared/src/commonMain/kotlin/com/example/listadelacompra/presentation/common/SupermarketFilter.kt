package com.example.listadelacompra.presentation.common

/** One option of the supermarket filter; several can be selected at once. */
sealed interface SupermarketFilter {
    /** Items not assigned to any supermarket. */
    data object NoSupermarket : SupermarketFilter
    data class Of(val supermarketId: Long) : SupermarketFilter
}
