package ua.chnu.kpp.recipes.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.chnu.kpp.recipes.domain.common.Result
import ua.chnu.kpp.recipes.domain.recipes.GetRecipesUseCase
import ua.chnu.kpp.recipes.domain.recipes.ObserveSavedRecipeIdsUseCase
import ua.chnu.kpp.recipes.domain.recipes.Recipe
import ua.chnu.kpp.recipes.domain.recipes.ToggleSavedRecipeUseCase

/**
 * First tab: the result of the HTTP request. The network list is combined with the flow of saved ids
 * from the database, so every bookmark (outlined / filled) always shows the real database state —
 * also right after the list is loaded and after a recipe is removed on the "Saved" tab.
 */
class RecipesViewModel(
    private val getRecipes: GetRecipesUseCase,
    observeSavedIds: ObserveSavedRecipeIdsUseCase,
    private val toggleSaved: ToggleSavedRecipeUseCase,
) : ViewModel() {

    private sealed interface Network {
        data object Loading : Network
        data object Error : Network
        data class Loaded(val recipes: List<Recipe>) : Network
    }

    private val network = MutableStateFlow<Network>(Network.Loading)

    val state: StateFlow<RecipesState> = combine(network, observeSavedIds()) { network, savedIds ->
        when (network) {
            Network.Loading -> RecipesState(isLoading = true)
            Network.Error -> RecipesState(isLoading = false, hasError = true)
            is Network.Loaded -> RecipesState(
                isLoading = false,
                items = network.recipes.map { RecipeItem(it, isSaved = it.id in savedIds) },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipesState())

    private val _effects = Channel<RecipesEffect>(Channel.BUFFERED)
    val effects: Flow<RecipesEffect> = _effects.receiveAsFlow()

    init {
        load()
    }

    fun onIntent(intent: RecipesIntent) {
        when (intent) {
            RecipesIntent.Retry -> load()
            is RecipesIntent.ToggleSaved -> viewModelScope.launch {
                val saved = toggleSaved(intent.recipe)
                _effects.send(
                    if (saved) RecipesEffect.Saved(intent.recipe.name) else RecipesEffect.Removed(intent.recipe.name)
                )
            }
        }
    }

    private fun load() {
        network.value = Network.Loading
        viewModelScope.launch {
            network.value = when (val result = getRecipes()) {
                is Result.Success -> Network.Loaded(result.data)
                is Result.Failure -> Network.Error
            }
        }
    }
}
