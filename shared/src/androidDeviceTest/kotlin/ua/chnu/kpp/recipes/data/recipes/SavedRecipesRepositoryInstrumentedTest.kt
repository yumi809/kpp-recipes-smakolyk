package ua.chnu.kpp.recipes.data.recipes

import android.content.Context
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ua.chnu.kpp.recipes.data.local.db.RecipesDatabase
import ua.chnu.kpp.recipes.data.local.db.getRoomDatabase
import ua.chnu.kpp.recipes.domain.recipes.Recipe
import ua.chnu.kpp.recipes.domain.recipes.ToggleSavedRecipeUseCase
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The whole data layer on a device: use case -> Room repository -> mappers -> DAO -> database file.
 * The file is created in the app's databases folder exactly like in the app (getRoomDatabase),
 * so the test also checks that data survives closing and reopening the database.
 */
@RunWith(AndroidJUnit4::class)
class SavedRecipesRepositoryInstrumentedTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dbFile = context.getDatabasePath("saved-recipes-instrumented-test.db")

    private val recipe = Recipe(
        id = 1, name = "Classic Margherita Pizza", cuisine = "Italian", difficulty = "Easy",
        imageUrl = "https://cdn.dummyjson.com/recipe-images/1.webp", rating = 4.6, reviewCount = 98,
        prepTimeMinutes = 20, cookTimeMinutes = 15, servings = 4, caloriesPerServing = 300,
        mealTypes = listOf("Dinner", "Lunch"), ingredients = listOf("Pizza dough", "Tomato sauce", "Mozzarella"),
    )

    private fun openDatabase(): RecipesDatabase =
        getRoomDatabase(Room.databaseBuilder<RecipesDatabase>(context, dbFile.absolutePath))

    @Before
    @After
    fun deleteFile() {
        context.deleteDatabase(dbFile.name)
    }

    @Test
    fun savedRecipe_isReadBackUnchanged() = runTest {
        val db = openDatabase()
        val repository = RoomSavedRecipesRepository(db.recipeDao())

        repository.save(recipe)

        assertTrue(repository.isSaved(1))
        assertEquals(listOf(recipe), repository.observeSaved().first())
        db.close()
    }

    @Test
    fun data_survivesReopeningTheDatabase() = runTest {
        openDatabase().apply {
            RoomSavedRecipesRepository(recipeDao()).save(recipe)
            close()
        }
        assertTrue(dbFile.exists())

        val reopened = openDatabase()
        assertEquals(setOf(1L), RoomSavedRecipesRepository(reopened.recipeDao()).observeSavedIds().first())
        assertEquals(recipe, RoomSavedRecipesRepository(reopened.recipeDao()).observeSaved().first().single())
        reopened.close()
    }

    @Test
    fun bookmarkToggle_savesThenDeletesFromTheDatabase() = runTest {
        val db = openDatabase()
        val toggle = ToggleSavedRecipeUseCase(RoomSavedRecipesRepository(db.recipeDao()))

        assertTrue(toggle(recipe))
        assertEquals(3, db.ingredientDao().observeByRecipe(1).first().size)

        assertFalse(toggle(recipe))
        assertTrue(db.recipeDao().observeSavedRecipes().first().isEmpty())
        assertTrue(db.ingredientDao().observeAll().first().isEmpty()) // children removed by CASCADE
        db.close()
    }
}
