package ua.chnu.kpp.recipes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import ua.chnu.kpp.recipes.domain.recipes.Recipe
import ua.chnu.kpp.recipes.domain.recipes.SavedRecipesRepository
import ua.chnu.kpp.recipes.domain.recipes.ToggleSavedRecipeUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ToggleSavedRecipeTest {

    private class FakeSavedRepository : SavedRecipesRepository {
        val saved = MutableStateFlow<Map<Long, Recipe>>(emptyMap())
        override fun observeSaved(): Flow<List<Recipe>> = saved.map { it.values.toList() }
        override fun observeSavedIds(): Flow<Set<Long>> = saved.map { it.keys }
        override suspend fun isSaved(id: Long) = id in saved.value
        override suspend fun save(recipe: Recipe) { saved.value = saved.value + (recipe.id to recipe) }
        override suspend fun remove(id: Long) { saved.value = saved.value - id }
    }

    private val recipe = Recipe(
        id = 7, name = "Pancakes", cuisine = "American", difficulty = "Easy", imageUrl = "", rating = 4.8,
        prepTimeMinutes = 10, cookTimeMinutes = 15, servings = 2, caloriesPerServing = 250,
        mealTypes = listOf("Breakfast"), ingredients = listOf("Flour", "Milk"),
    )

    @Test
    fun firstPressSaves_secondPressRemoves() = runTest {
        val repository = FakeSavedRepository()
        val toggle = ToggleSavedRecipeUseCase(repository)

        assertTrue(toggle(recipe))
        assertEquals(setOf(7L), repository.saved.value.keys)

        assertFalse(toggle(recipe))
        assertTrue(repository.saved.value.isEmpty())
    }
}
