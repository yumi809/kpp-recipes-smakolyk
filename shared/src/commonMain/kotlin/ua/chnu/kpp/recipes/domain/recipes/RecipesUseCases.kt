package ua.chnu.kpp.recipes.domain.recipes

import kotlinx.coroutines.flow.Flow
import ua.chnu.kpp.recipes.domain.common.Result

class GetRecipesUseCase(private val repository: RecipesRepository) {
    suspend operator fun invoke(): Result<List<Recipe>> = repository.getRecipes()
}

class ObserveSavedRecipesUseCase(private val repository: SavedRecipesRepository) {
    operator fun invoke(): Flow<List<Recipe>> = repository.observeSaved()
}

class ObserveSavedRecipeIdsUseCase(private val repository: SavedRecipesRepository) {
    operator fun invoke(): Flow<Set<Long>> = repository.observeSavedIds()
}

/**
 * Bookmark button: the first press saves the recipe to the database, the second press deletes it.
 * Returns the new state (`true` = saved).
 */
class ToggleSavedRecipeUseCase(private val repository: SavedRecipesRepository) {
    suspend operator fun invoke(recipe: Recipe): Boolean =
        if (repository.isSaved(recipe.id)) {
            repository.remove(recipe.id)
            false
        } else {
            repository.save(recipe)
            true
        }
}

class RemoveSavedRecipeUseCase(private val repository: SavedRecipesRepository) {
    suspend operator fun invoke(id: Long) = repository.remove(id)
}
