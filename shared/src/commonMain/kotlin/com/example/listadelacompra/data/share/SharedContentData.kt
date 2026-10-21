package com.example.listadelacompra.data.share

import kotlinx.serialization.Serializable

/**
 * What a link shared in the app's own format carries: a [list] or a [recipe]. [app] tells it apart
 * from any other JSON. Bump [CURRENT_VERSION] when the format changes in a way older apps can't
 * read.
 */
@Serializable
data class SharedContentData(
    val app: String = APP_ID,
    val version: Int = CURRENT_VERSION,
    val list: SharedListData? = null,
    val recipe: SharedRecipeData? = null
) {
    companion object {
        const val APP_ID = "listadelacompra"
        const val CURRENT_VERSION = 1
    }
}

@Serializable
data class SharedListData(val name: String, val items: List<SharedItemData> = emptyList())

@Serializable
data class SharedRecipeData(
    val name: String,
    val instructions: String = "",
    val prepMinutes: Int? = null,
    val ingredients: List<SharedItemData> = emptyList(),
    /** Missing in links sent before recipes said how many people they are for. */
    val servings: Int? = null
)

/** [unit] is the name of an [com.example.listadelacompra.domain.model.ItemUnit]. */
@Serializable
data class SharedItemData(
    val name: String,
    val quantity: Int,
    val unit: String,
    val category: String? = null
)
