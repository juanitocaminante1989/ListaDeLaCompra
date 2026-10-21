package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.share.SharedContentData
import com.example.listadelacompra.data.share.SharedItemData
import com.example.listadelacompra.data.share.SharedListData
import com.example.listadelacompra.data.share.SharedRecipeData
import com.example.listadelacompra.domain.model.DEFAULT_SERVINGS
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.ReceivedShare
import com.example.listadelacompra.domain.model.SharedContent
import com.example.listadelacompra.domain.model.SharedItem
import com.example.listadelacompra.domain.model.SharedList
import com.example.listadelacompra.domain.model.SharedRecipe
import com.example.listadelacompra.domain.repository.SharedContentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64

/**
 * Shared links as `listadelacompra://compartir?d=…`, carrying the JSON of [SharedContentData] in
 * URL-safe base64 so nothing goes through a server; what was received is kept in memory until it's
 * handled. `AndroidManifest.xml` and `Info.plist` open the app with the links of this scheme.
 */
class SharedContentRepositoryImpl : SharedContentRepository {

    private val json = Json { ignoreUnknownKeys = true }

    private val base64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

    private val received = MutableStateFlow<ReceivedShare?>(null)

    override fun encodeLink(content: SharedContent): String {
        val items = content.items.map { it.toData() }
        val data = when (content) {
            is SharedList -> SharedContentData(list = SharedListData(content.name, items))
            is SharedRecipe -> SharedContentData(
                recipe = SharedRecipeData(content.name, content.instructions, content.prepMinutes, items, content.servings)
            )
        }
        return LINK_PREFIX + base64.encode(json.encodeToString(data).encodeToByteArray())
    }

    override fun decodeLink(link: String): SharedContent? {
        val payload = link.trim().takeIf { it.startsWith(LINK_PREFIX) }?.removePrefix(LINK_PREFIX)
            // Anything after the payload, like other parameters some apps add, is left out.
            ?.substringBefore('&')?.substringBefore('#')
            ?: return null
        val data = try {
            json.decodeFromString<SharedContentData>(base64.decode(payload).decodeToString())
        } catch (_: SerializationException) {
            return null
        } catch (_: IllegalArgumentException) {
            return null
        }
        if (data.app != SharedContentData.APP_ID) return null
        data.list?.let { list -> return SharedList(list.name, list.items.map { it.toDomain() }) }
        data.recipe?.let { recipe ->
            return SharedRecipe(
                recipe.name,
                recipe.instructions,
                recipe.prepMinutes,
                recipe.ingredients.map { it.toDomain() },
                recipe.servings ?: DEFAULT_SERVINGS
            )
        }
        return null
    }

    override fun getReceived(): Flow<ReceivedShare?> = received

    override fun setReceived(share: ReceivedShare?) {
        received.value = share
    }

    private fun SharedItem.toData() = SharedItemData(name, quantity, unit.name, categoryName)

    // A unit added by a later version of the app is read as units.
    private fun SharedItemData.toDomain() = SharedItem(
        name = name,
        quantity = quantity,
        unit = ItemUnit.entries.firstOrNull { it.name == unit } ?: ItemUnit.UNITS,
        categoryName = category
    )

    private companion object {
        const val LINK_PREFIX = "listadelacompra://compartir?d="
    }
}
