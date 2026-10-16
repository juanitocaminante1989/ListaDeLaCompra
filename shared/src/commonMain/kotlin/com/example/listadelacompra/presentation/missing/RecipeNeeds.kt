package com.example.listadelacompra.presentation.missing

import com.example.listadelacompra.domain.recipe.IngredientNeed
import kotlinx.datetime.LocalDate

/** A planned recipe of the week, the days it is planned for and the items it needs. */
data class RecipeNeedGroup(
    val recipeId: Long,
    val recipeName: String,
    val dates: List<LocalDate>,
    val needs: List<IngredientNeed>
)

/**
 * [needs] regrouped by the recipes that need them, in the order the recipes come in the week; an
 * item several recipes need shows up under each of them. Within a recipe, what is missing comes
 * first, then what is in the list, then what is bought.
 */
fun needsByRecipe(needs: List<IngredientNeed>): List<RecipeNeedGroup> =
    needs
        .flatMap { need -> need.sources.map { source -> source to need } }
        .groupBy({ it.first.recipeId }) { it }
        .map { (recipeId, pairs) ->
            val source = pairs.first().first
            RecipeNeedGroup(
                recipeId = recipeId,
                recipeName = source.recipeName,
                dates = source.dates.sorted(),
                needs = pairs.map { it.second }.sortedWith(compareBy({ it.status.ordinal }, { it.name.lowercase() }))
            )
        }
        .sortedWith(compareBy({ it.dates.firstOrNull() }, { it.recipeName.lowercase() }))
