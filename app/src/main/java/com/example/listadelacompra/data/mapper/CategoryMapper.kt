package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.CategoryEntity
import com.example.listadelacompra.domain.model.Category

fun CategoryEntity.toDomain(): Category = Category(id = id, name = name)

fun Category.toEntity(): CategoryEntity = CategoryEntity(id = id, name = name)
