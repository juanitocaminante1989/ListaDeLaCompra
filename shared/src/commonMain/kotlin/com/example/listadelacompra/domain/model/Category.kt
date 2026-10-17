package com.example.listadelacompra.domain.model

/** A way to group items, such as fruit or dairy. Names are unique. */
data class Category(
    val id: Long = 0,
    val name: String
)
