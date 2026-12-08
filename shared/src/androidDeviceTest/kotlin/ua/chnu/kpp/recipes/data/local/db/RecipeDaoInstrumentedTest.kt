package ua.chnu.kpp.recipes.data.local.db

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ua.chnu.kpp.recipes.data.local.db.entity.IngredientEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeDetailsEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeMealTypeEntity
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Instrumented test: runs on an Android device / emulator against the real SQLite engine
 * that the app uses (bundled driver), with an in-memory database created from the Android Context.
 */
@RunWith(AndroidJUnit4::class)
class RecipeDaoInstrumentedTest {

    private lateinit var db: RecipesDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder<RecipesDatabase>(context)
            .setDriver(BundledSQLiteDriver())
            .build()
    }

    @After
    fun closeDb() = db.close()

    private fun recipe(id: Long, savedAt: Long = id) = RecipeEntity(
        id = id, name = "Recipe $id", cuisine = "Italian", difficulty = "Easy",
        imageUrl = "img$id", rating = 4.5, savedAt = savedAt, reviewCount = 10,
    )

    private fun details(recipeId: Long) = RecipeDetailsEntity(
        recipeId = recipeId, prepTimeMinutes = 20, cookTimeMinutes = 15, servings = 4, caloriesPerServing = 300,
    )

    private fun ingredients(recipeId: Long, vararg names: String) =
        names.mapIndexed { i, n -> IngredientEntity(recipeId = recipeId, position = i, name = n) }

    @Test
    fun insertWithChildren_readsOneToOneAndOneToMany() = runTest {
        val dao = db.recipeDao()
        assertTrue(
            dao.insertWithChildren(
                recipe(1), details(1), ingredients(1, "Dough", "Tomato", "Cheese"),
                mealTypes = listOf(RecipeMealTypeEntity(1, "Dinner"), RecipeMealTypeEntity(1, "Lunch")),
            )
        )

        val saved = dao.observeSavedRecipes().first().single()
        assertEquals("Recipe 1", saved.recipe.name)
        assertEquals(10, saved.recipe.reviewCount)
        assertEquals(15, saved.details?.cookTimeMinutes) // 1:1
        assertEquals(listOf("Dough", "Tomato", "Cheese"), saved.ingredients.sortedBy { it.position }.map { it.name }) // 1:N
        assertEquals(setOf("Dinner", "Lunch"), saved.mealTypes.map { it.mealType }.toSet()) // 1:N
    }

    @Test
    fun duplicateInsert_isIgnored_andChildrenAreNotDoubled() = runTest {
        val dao = db.recipeDao()
        assertTrue(dao.insertWithChildren(recipe(1), details(1), ingredients(1, "A")))
        assertFalse(dao.insertWithChildren(recipe(1), details(1), ingredients(1, "A")))

        assertEquals(1, db.recipeDetailsDao().observeAll().first().size)
        assertEquals(1, db.ingredientDao().observeAll().first().size)
    }

    @Test
    fun deleteRecipe_cascadesToAllChildTables() = runTest {
        val dao = db.recipeDao()
        dao.insertWithChildren(recipe(1), details(1), ingredients(1, "A", "B"), listOf(RecipeMealTypeEntity(1, "Dinner")))
        dao.insertWithChildren(recipe(2), details(2), ingredients(2, "C"))

        assertEquals(1, dao.deleteById(1))

        assertFalse(dao.exists(1))
        assertNull(db.recipeDetailsDao().getByRecipeId(1))
        assertEquals(listOf("C"), db.ingredientDao().observeAll().first().map { it.name })
        assertTrue(dao.observeSavedRecipes().first().single().mealTypes.isEmpty())
    }

    @Test
    fun observeSavedIds_emitsNewValueAfterEveryChange() = runTest {
        val dao = db.recipeDao()
        assertEquals(emptyList(), dao.observeSavedIds().first())

        dao.insertWithChildren(recipe(1, savedAt = 100), details(1), emptyList())
        dao.insertWithChildren(recipe(2, savedAt = 200), details(2), emptyList())
        assertEquals(setOf(1L, 2L), dao.observeSavedIds().first().toSet())
        assertEquals(listOf(2L, 1L), dao.observeSavedRecipes().first().map { it.recipe.id }) // newest first

        dao.deleteById(2)
        assertEquals(listOf(1L), dao.observeSavedIds().first())
    }

    @Test
    fun childDaos_updateAndDelete() = runTest {
        db.recipeDao().insertWithChildren(recipe(1), details(1), ingredients(1, "Salt"))

        val detailsDao = db.recipeDetailsDao()
        val stored = detailsDao.getByRecipeId(1)!!
        detailsDao.update(stored.copy(servings = 6))
        assertEquals(6, detailsDao.getByRecipeId(1)?.servings)

        val ingredientDao = db.ingredientDao()
        val salt = ingredientDao.observeByRecipe(1).first().single()
        ingredientDao.update(salt.copy(name = "Sea salt"))
        assertEquals("Sea salt", ingredientDao.observeByRecipe(1).first().single().name)
        ingredientDao.deleteById(salt.id)
        assertTrue(ingredientDao.observeAll().first().isEmpty())
    }
}
