package com.example.listadelacompra.presentation.received

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.ReceivedShare
import com.example.listadelacompra.domain.model.SharedList
import com.example.listadelacompra.domain.model.SharedRecipe
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.share.AddSharedListUseCase
import com.example.listadelacompra.domain.usecase.share.DismissReceivedShareUseCase
import com.example.listadelacompra.domain.usecase.share.GetReceivedShareUseCase
import com.example.listadelacompra.domain.usecase.share.SaveSharedRecipeUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * What was received from outside the app: [received] is null once it's handled. A list goes to a
 * new list unless [targetList] is set; [lists] are the user's lists to pick from.
 */
data class ReceivedShareUiState(
    val isLoaded: Boolean = false,
    val received: ReceivedShare? = null,
    val lists: List<ShoppingList> = emptyList(),
    val targetList: ShoppingList? = null,
    val isSaving: Boolean = false
)

/** Where the received content ended up, to open it. */
sealed interface ReceivedShareResult {
    data class ListAdded(val listId: Long, val listName: String) : ReceivedShareResult
    data class RecipeSaved(val recipeId: Long) : ReceivedShareResult
}

/** Shows what was received and adds it: a list to a new or an existing list, a recipe as a new one. */
class ReceivedShareViewModel(
    getReceivedShare: GetReceivedShareUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    private val addSharedList: AddSharedListUseCase,
    private val saveSharedRecipe: SaveSharedRecipeUseCase,
    private val dismissReceivedShare: DismissReceivedShareUseCase
) : ViewModel() {

    private val targetListId = MutableStateFlow<Long?>(null)
    private val isSaving = MutableStateFlow(false)

    private val _result = MutableStateFlow<ReceivedShareResult?>(null)
    val result: StateFlow<ReceivedShareResult?> = _result.asStateFlow()

    val uiState: StateFlow<ReceivedShareUiState> = combine(
        getReceivedShare(),
        getShoppingLists(),
        targetListId,
        isSaving
    ) { received, lists, targetId, saving ->
        ReceivedShareUiState(
            isLoaded = true,
            received = received,
            lists = lists,
            // A list deleted meanwhile falls back to a new list.
            targetList = lists.firstOrNull { it.id == targetId },
            isSaving = saving
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReceivedShareUiState())

    /** Adds a received list to [listId], or to a new list when null. */
    fun selectTargetList(listId: Long?) {
        targetListId.value = listId
    }

    /** Adds what was received and forgets it; [result] then says where it went. */
    fun add() {
        val state = uiState.value
        val content = (state.received as? ReceivedShare.Content)?.content ?: return
        if (state.isSaving) return
        isSaving.value = true
        viewModelScope.launch {
            _result.value = when (content) {
                is SharedList -> {
                    val target = state.targetList
                    ReceivedShareResult.ListAdded(addSharedList(content, target?.id), target?.name ?: content.name.trim())
                }
                is SharedRecipe -> ReceivedShareResult.RecipeSaved(saveSharedRecipe(content))
            }
            dismissReceivedShare()
        }
    }

    /** Forgets what was received without adding it. */
    fun dismiss() = dismissReceivedShare()
}
