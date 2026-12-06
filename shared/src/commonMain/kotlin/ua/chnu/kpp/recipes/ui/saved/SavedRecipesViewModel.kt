package ua.chnu.kpp.recipes.ui.saved

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.chnu.kpp.recipes.domain.recipes.ObserveSavedRecipesUseCase
import ua.chnu.kpp.recipes.domain.recipes.Recipe
import ua.chnu.kpp.recipes.domain.recipes.RemoveSavedRecipeUseCase

@Immutable
data class SavedState(val isLoading: Boolean = true, val recipes: List<Recipe> = emptyList())

sealed interface SavedIntent {
    data class Remove(val id: Long) : SavedIntent
}

/** Second tab: the result of the SQL query (recipes with their 1:1 details and 1:N ingredients). */
class SavedRecipesViewModel(
    observeSaved: ObserveSavedRecipesUseCase,
    private val removeSaved: RemoveSavedRecipeUseCase,
) : ViewModel() {

    val state: StateFlow<SavedState> = observeSaved()
        .map { SavedState(isLoading = false, recipes = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedState())

    fun onIntent(intent: SavedIntent) {
        when (intent) {
            is SavedIntent.Remove -> viewModelScope.launch { removeSaved(intent.id) }
        }
    }
}
