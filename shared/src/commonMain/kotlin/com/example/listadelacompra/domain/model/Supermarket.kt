package com.example.listadelacompra.domain.model

/** A supermarket and the items that can be bought there ([itemIds]). */
data class Supermarket(
    val id: Long = 0,
    val name: String,
    val itemIds: Set<Long> = emptySet()
)
