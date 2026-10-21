package com.example.listadelacompra.domain.model

/**
 * A list or a recipe as one user sends it to another in the app's own format. It carries names
 * instead of ids, which mean nothing on someone else's phone: whoever adds it joins it to their
 * own items and categories by name.
 */
sealed interface SharedContent {
    val name: String
    val items: List<SharedItem>
}

/** A shopping list sent to someone else: its [name] and the [items] to buy. */
data class SharedList(
    override val name: String,
    override val items: List<SharedItem>
) : SharedContent

/** A recipe sent to someone else, with its ingredients as [items]. */
data class SharedRecipe(
    override val name: String,
    val instructions: String,
    val prepMinutes: Int?,
    override val items: List<SharedItem>
) : SharedContent

/** An item of a [SharedContent]: [quantity] of it in [unit], and its category's name if it has one. */
data class SharedItem(
    val name: String,
    val quantity: Int,
    val unit: ItemUnit,
    val categoryName: String? = null
)

/** A file ready to be shared: the name to suggest for it and its contents. */
data class ShareFile(val fileName: String, val content: String)

/** What the app was given to open from outside, waiting for the user to add it or dismiss it. */
sealed interface ReceivedShare {
    data class Content(val content: SharedContent) : ReceivedShare

    /** The file isn't one of the app's, or it is damaged. */
    data object Unreadable : ReceivedShare
}
