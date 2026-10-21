package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.share.SharedFileData
import com.example.listadelacompra.data.share.SharedItemData
import com.example.listadelacompra.data.share.SharedListData
import com.example.listadelacompra.data.share.SharedRecipeData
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

/** Shared files as JSON ([SharedFileData]); what was received is kept in memory until it's handled. */
class SharedContentRepositoryImpl : SharedContentRepository {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val received = MutableStateFlow<ReceivedShare?>(null)

    override fun encode(content: SharedContent): String {
        val items = content.items.map { it.toData() }
        val data = when (content) {
            is SharedList -> SharedFileData(list = SharedListData(content.name, items))
            is SharedRecipe -> SharedFileData(
                recipe = SharedRecipeData(content.name, content.instructions, content.prepMinutes, items)
            )
        }
        return json.encodeToString(data)
    }

    override fun decode(text: String): SharedContent? {
        val data = try {
            json.decodeFromString<SharedFileData>(text)
        } catch (_: SerializationException) {
            return null
        } catch (_: IllegalArgumentException) {
            return null
        }
        if (data.app != SharedFileData.APP_ID) return null
        data.list?.let { list -> return SharedList(list.name, list.items.map { it.toDomain() }) }
        data.recipe?.let { recipe ->
            return SharedRecipe(recipe.name, recipe.instructions, recipe.prepMinutes, recipe.ingredients.map { it.toDomain() })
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
}
