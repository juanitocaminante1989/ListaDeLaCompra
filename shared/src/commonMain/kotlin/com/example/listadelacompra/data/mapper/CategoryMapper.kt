package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.CategoryEntity
import com.example.listadelacompra.domain.model.Category

/** The category this row stands for. */
fun CategoryEntity.toDomain(): Category = Category(id = id, name = name)

/** The row that stores this category. */
fun Category.toEntity(): CategoryEntity = CategoryEntity(id = id, name = name)
