package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.recipe.RecipeInterpreter
import com.example.listadelacompra.domain.recipe.cleaned
import com.example.listadelacompra.domain.recipe.linkedTo
import com.example.listadelacompra.domain.repository.ItemRepository
import kotlinx.coroutines.flow.first

/**
 * Reads the recipe a free [text] describes with the on-device model, keeps only what a recipe
 * can hold ([cleaned]) and links each ingredient to the catalogue item of the same name
 * ([linkedTo]), so reviewing and saving it doesn't fill the catalogue with look-alikes. Nothing is
 * saved: the draft goes to the editor.
 */
class InterpretRecipeTextUseCase(
    private val interpreter: RecipeInterpreter,
    private val items: ItemRepository
) {
    suspend operator fun invoke(text: String): RecipeDraft =
        interpreter.interpret(text.trim()).cleaned().linkedTo(items.getItems().first())
}
