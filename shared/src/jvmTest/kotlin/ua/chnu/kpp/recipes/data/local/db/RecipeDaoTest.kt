package ua.chnu.kpp.recipes.data.local.db

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ua.chnu.kpp.recipes.data.local.db.entity.IngredientEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeDetailsEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeMealTypeEntity
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecipeDaoTest {
    private lateinit var db: RecipesDatabase

    @BeforeTest
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder<RecipesDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
    }

    @AfterTest
    fun tearDown() = db.close()

    private fun recipe(id: Long, name: String = "Recipe $id", savedAt: Long = id) = RecipeEntity(
        id = id, name = name, cuisine = "Italian", difficulty = "Easy", imageUrl = "img$id", rating = 4.5, savedAt = savedAt,
    )

    private fun details(recipeId: Long) = RecipeDetailsEntity(
        recipeId = recipeId, prepTimeMinutes = 20, cookTimeMinutes = 15, servings = 4,
        caloriesPerServing = 300,
    )

    private fun ingredients(recipeId: Long, vararg names: String) =
        names.mapIndexed { i, n -> IngredientEntity(recipeId = recipeId, position = i, name = n) }

    @Test
    fun insertWithChildren_andReadRelations() = runTest {
        val dao = db.recipeDao()
        assertTrue(dao.insertWithChildren(recipe(1, "Pizza"), details(1), ingredients(1, "Dough", "Tomato", "Cheese")))

        // 1:1
        val withDetails = dao.observeRecipeWithDetails(1).first()
        assertEquals("Pizza", withDetails?.recipe?.name)
        assertEquals(15, withDetails?.details?.cookTimeMinutes)

        // 1:N
        val withIngredients = dao.observeRecipeWithIngredientsList().first().single()
        assertEquals(listOf("Dough", "Tomato", "Cheese"), withIngredients.ingredients.sortedBy { it.position }.map { it.name })

        assertEquals(listOf(1L), dao.observeSavedIds().first())
    }

    @Test
    fun mealTypes_savedAsRows_andDeletedWithRecipe() = runTest {
        val dao = db.recipeDao()
        dao.insertWithChildren(
            recipe(1), details(1), emptyList(),
            mealTypes = listOf(RecipeMealTypeEntity(1, "Dinner"), RecipeMealTypeEntity(1, "Lunch")),
        )
        assertEquals(setOf("Dinner", "Lunch"), dao.observeSavedRecipes().first().single().mealTypes.map { it.mealType }.toSet())

        dao.deleteById(1)
        assertTrue(dao.observeSavedRecipes().first().isEmpty())
    }

    @Test
    fun secondInsertOfSameRecipe_isIgnored() = runTest {
        val dao = db.recipeDao()
        assertTrue(dao.insertWithChildren(recipe(1), details(1), ingredients(1, "A")))
        assertFalse(dao.insertWithChildren(recipe(1), details(1), ingredients(1, "A")))
        assertEquals(1, db.recipeDetailsDao().observeAll().first().size)
        assertEquals(1, db.ingredientDao().observeAll().first().size)
    }

    @Test
    fun deleteById_cascadesToDetailsAndIngredients() = runTest {
        val dao = db.recipeDao()
        dao.insertWithChildren(recipe(1), details(1), ingredients(1, "A", "B"))
        dao.insertWithChildren(recipe(2), details(2), ingredients(2, "C"))

        assertEquals(1, dao.deleteById(1))

        assertFalse(dao.exists(1))
        assertNull(db.recipeDetailsDao().getByRecipeId(1))
        assertEquals(listOf("C"), db.ingredientDao().observeAll().first().map { it.name })
        assertEquals(listOf(2L), dao.observeAll().first().map { it.id })
    }

    @Test
    fun savedRecipes_newestFirst() = runTest {
        val dao = db.recipeDao()
        dao.insertWithChildren(recipe(1, savedAt = 100), details(1), emptyList())
        dao.insertWithChildren(recipe(2, savedAt = 200), details(2), emptyList())
        assertEquals(listOf(2L, 1L), dao.observeSavedRecipes().first().map { it.recipe.id })
    }

    @Test
    fun detailsAndIngredientDaos_updateAndDelete() = runTest {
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

        detailsDao.deleteById(stored.id)
        assertNull(db.recipeDao().observeRecipeWithDetails(1).first()?.details)
    }
}
