package ua.chnu.kpp.recipes.ui.recipes

import androidx.compose.runtime.Immutable
import ua.chnu.kpp.recipes.domain.recipes.Recipe

/** One row of the network list: the recipe plus whether it is already in the database. */
@Immutable
data class RecipeItem(val recipe: Recipe, val isSaved: Boolean)

@Immutable
data class RecipesState(
    val isLoading: Boolean = true,
    val items: List<RecipeItem> = emptyList(),
    val hasError: Boolean = false,
)

sealed interface RecipesIntent {
    data object Retry : RecipesIntent
    data class ToggleSaved(val recipe: Recipe) : RecipesIntent
}

sealed interface RecipesEffect {
    data class Saved(val name: String) : RecipesEffect
    data class Removed(val name: String) : RecipesEffect
}
