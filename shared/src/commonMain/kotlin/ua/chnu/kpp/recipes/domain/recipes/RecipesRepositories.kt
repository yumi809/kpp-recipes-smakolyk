package ua.chnu.kpp.recipes.domain.recipes

import kotlinx.coroutines.flow.Flow
import ua.chnu.kpp.recipes.domain.common.Result

/** Recipes from the network (first tab). */
interface RecipesRepository {
    suspend fun getRecipes(): Result<List<Recipe>>
}

/** Recipes stored in the local database (second tab). */
interface SavedRecipesRepository {
    fun observeSaved(): Flow<List<Recipe>>
    fun observeSavedIds(): Flow<Set<Long>>
    suspend fun isSaved(id: Long): Boolean
    suspend fun save(recipe: Recipe)
    suspend fun remove(id: Long)
}
