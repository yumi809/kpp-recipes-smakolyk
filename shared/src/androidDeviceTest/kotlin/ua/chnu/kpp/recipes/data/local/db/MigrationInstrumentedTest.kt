package ua.chnu.kpp.recipes.data.local.db

import android.content.Context
import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Migrations on a real device: the helper creates a database file of an old version from the exported
 * schemas (packed into the test APK as assets), runs the migrations and validates the result.
 */
@RunWith(AndroidJUnit4::class)
class MigrationInstrumentedTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dbFile = context.getDatabasePath("migration-instrumented-test.db")

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        file = dbFile,
        driver = BundledSQLiteDriver(),
        databaseClass = RecipesDatabase::class,
        databaseFactory = { RecipesDatabaseConstructor.initialize() },
    )

    /** Every test starts without a file: the helper refuses to create an old version over an existing database. */
    @Before
    fun deleteOldFile() {
        context.deleteDatabase(dbFile.name)
    }

    private fun SQLiteConnection.insertVersion1Recipe() {
        execSQL(
            "INSERT INTO recipes (id, name, cuisine, difficulty, image, rating, saved_at) " +
                "VALUES (1, 'Classic Margherita Pizza', 'Italian', 'Easy', 'https://cdn.dummyjson.com/recipe-images/1.webp', 4.6, 100)"
        )
        execSQL(
            "INSERT INTO recipe_details (id, recipe_id, prep_time_minutes, cook_time_minutes, servings, calories_per_serving, meal_types) " +
                "VALUES (10, 1, 20, 15, 4, 300, 'Dinner, Lunch')"
        )
        execSQL("INSERT INTO ingredients (id, recipe_id, position, name) VALUES (100, 1, 0, 'Pizza dough')")
        execSQL("INSERT INTO ingredients (id, recipe_id, position, name) VALUES (101, 1, 1, 'Tomato sauce')")
    }

    @Test
    fun migrateAll_from1To4_keepsData() = runTest {
        helper.createDatabase(1).apply {
            insertVersion1Recipe()
            close()
        }

        val connection = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))

        connection.prepare(
            "SELECT r.name, r.image_url, r.review_count, d.id FROM recipes r JOIN recipe_details d ON d.recipe_id = r.id"
        ).use {
            assertTrue(it.step())
            assertEquals("Classic Margherita Pizza", it.getText(0))
            assertEquals("https://cdn.dummyjson.com/recipe-images/1.webp", it.getText(1))
            assertEquals(0, it.getLong(2))
            assertEquals(10, it.getLong(3)) // id of the 1:1 row did not change
        }
        connection.prepare("SELECT meal_type FROM recipe_meal_types WHERE recipe_id = 1 ORDER BY meal_type").use {
            assertTrue(it.step()); assertEquals("Dinner", it.getText(0))
            assertTrue(it.step()); assertEquals("Lunch", it.getText(0))
            assertFalse(it.step())
        }
        connection.prepare("PRAGMA foreign_key_check").use { assertFalse(it.step(), "No broken foreign keys") }
        connection.close()
    }

    /** The app's own configuration (getRoomDatabase) opens a version 1 file and reads it through the DAO. */
    @Test
    fun appConfiguration_opensVersion1Database() = runTest {
        helper.createDatabase(1).apply {
            insertVersion1Recipe()
            close()
        }

        val db = getRoomDatabase(Room.databaseBuilder<RecipesDatabase>(context, dbFile.absolutePath))
        val saved = db.recipeDao().observeSavedRecipes().first().single()
        assertEquals("Classic Margherita Pizza", saved.recipe.name)
        assertEquals(15, saved.details?.cookTimeMinutes)
        assertEquals(listOf("Pizza dough", "Tomato sauce"), saved.ingredients.sortedBy { it.position }.map { it.name })
        assertEquals(setOf("Dinner", "Lunch"), saved.mealTypes.map { it.mealType }.toSet())
        db.close()
    }
}
