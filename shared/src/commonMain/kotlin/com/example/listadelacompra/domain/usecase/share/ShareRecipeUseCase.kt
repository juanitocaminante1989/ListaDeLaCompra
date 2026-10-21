package com.example.listadelacompra.domain.usecase.share

import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.ShareFile
import com.example.listadelacompra.domain.model.SharedItem
import com.example.listadelacompra.domain.model.SharedRecipe
import com.example.listadelacompra.domain.repository.CategoryRepository
import com.example.listadelacompra.domain.repository.SharedContentRepository

/** The file to share [recipe] in the app's own format: every ingredient, its preparation and time. */
class ShareRecipeUseCase(
    private val categoryRepository: CategoryRepository,
    private val sharedContentRepository: SharedContentRepository
) {
    suspend operator fun invoke(recipe: Recipe): ShareFile {
        val categories = categoryRepository.namesById()
        val content = SharedRecipe(
            name = recipe.name,
            instructions = recipe.instructions,
            prepMinutes = recipe.prepMinutes,
            items = recipe.ingredients.map { SharedItem(it.name, it.quantity, it.unit, it.categoryId?.let(categories::get)) }
        )
        return ShareFile(shareFileName(recipe.name), sharedContentRepository.encode(content))
    }
}
