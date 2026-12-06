package ua.chnu.kpp.recipes.data.recipes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ua.chnu.kpp.recipes.data.local.db.dao.RecipeDao
import ua.chnu.kpp.recipes.domain.recipes.Recipe
import ua.chnu.kpp.recipes.domain.recipes.SavedRecipesRepository
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
internal class RoomSavedRecipesRepository(
    private val recipeDao: RecipeDao,
    private val clock: Clock = Clock.System,
) : SavedRecipesRepository {

    override fun observeSaved(): Flow<List<Recipe>> =
        recipeDao.observeSavedRecipes().map { list -> list.map { it.toDomain() } }

    override fun observeSavedIds(): Flow<Set<Long>> = recipeDao.observeSavedIds().map { it.toSet() }

    override suspend fun isSaved(id: Long): Boolean = recipeDao.exists(id)

    override suspend fun save(recipe: Recipe) {
        recipeDao.insertWithChildren(
            recipe = recipe.toEntity(savedAt = clock.now().toEpochMilliseconds()),
            details = recipe.toDetailsEntity(),
            ingredients = recipe.toIngredientEntities(),
            mealTypes = recipe.toMealTypeEntities(),
        )
    }

    override suspend fun remove(id: Long) {
        recipeDao.deleteById(id)
    }
}
