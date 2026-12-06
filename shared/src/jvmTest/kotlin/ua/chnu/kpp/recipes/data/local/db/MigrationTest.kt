package ua.chnu.kpp.recipes.data.local.db

import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Creates a database of an old version from `shared/schemas`, runs the migrations and lets Room
 * validate the result against the exported schema of the new version.
 * Rows are inserted with raw SQL: DAOs always expect the latest schema.
 */
class MigrationTest {

    private val databasePath: Path = Files.createTempDirectory("migration-test").resolve("test.db")

    @get:Rule
    val helper = MigrationTestHelper(
        schemaDirectoryPath = Path.of("schemas"),
        databasePath = databasePath,
        driver = BundledSQLiteDriver(),
        databaseClass = RecipesDatabase::class,
        databaseFactory = { RecipesDatabaseConstructor.initialize() },
    )

    @Test
    fun migrate1To2_oldRowsGetDefaultReviewCount() = runTest {
        helper.createDatabase(1).apply {
            insertVersion1Recipe(this)
            close()
        }

        val connection = helper.runMigrationsAndValidate(2)

        connection.querySingleRow("SELECT name, review_count FROM recipes WHERE id = 1") {
            assertEquals("Classic Margherita Pizza", getText(0))
            assertEquals(0, getLong(1))
        }
        connection.close()
    }

    @Test
    fun migrate2To3_keepsDataInRenamedColumn() = runTest {
        helper.createDatabase(2).apply {
            insertVersion1Recipe(this) // the v1 columns still exist in v2, review_count gets its default
            execSQL("UPDATE recipes SET review_count = 98 WHERE id = 1")
            close()
        }

        val connection = helper.runMigrationsAndValidate(3)

        connection.querySingleRow("SELECT image_url, review_count FROM recipes WHERE id = 1") {
            assertEquals("https://cdn.dummyjson.com/recipe-images/1.webp", getText(0))
            assertEquals(98, getLong(1))
        }
        // `recipes` is recreated by Room (DROP + RENAME) - the children with ON DELETE CASCADE must survive
        connection.querySingleRow("SELECT COUNT(*) FROM ingredients WHERE recipe_id = 1") { assertEquals(2, getLong(0)) }
        connection.querySingleRow("SELECT COUNT(*) FROM recipe_details WHERE recipe_id = 1") { assertEquals(1, getLong(0)) }
        connection.close()
    }

    @Test
    fun migrate3To4_splitsMealTypesIntoTable_keepsIdsAndLinks() = runTest {
        helper.createDatabase(3).apply {
            execSQL(
                "INSERT INTO recipes (id, name, cuisine, difficulty, image_url, rating, saved_at, review_count) " +
                    "VALUES (1, 'Pizza', 'Italian', 'Easy', 'img1', 4.6, 100, 98), (2, 'Cookies', 'American', 'Easy', 'img2', 4.9, 200, 10)"
            )
            execSQL(
                "INSERT INTO recipe_details (id, recipe_id, prep_time_minutes, cook_time_minutes, servings, calories_per_serving, meal_types) " +
                    "VALUES (10, 1, 20, 15, 4, 300, 'Dinner, Lunch'), (20, 2, 15, 10, 24, 150, '')"
            )
            close()
        }

        val connection = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))

        // transformation: one text value -> one row per meal type, spaces trimmed, empty list -> no rows
        connection.prepare("SELECT recipe_id, meal_type FROM recipe_meal_types ORDER BY recipe_id, meal_type").use {
            assertTrue(it.step()); assertEquals(1, it.getLong(0)); assertEquals("Dinner", it.getText(1))
            assertTrue(it.step()); assertEquals(1, it.getLong(0)); assertEquals("Lunch", it.getText(1))
            assertFalse(it.step(), "The recipe with an empty list gets no rows")
        }
        // the ids of recipe_details did not change and the rows still point to the same recipes
        connection.prepare("SELECT id, recipe_id, servings FROM recipe_details ORDER BY id").use {
            assertTrue(it.step()); assertEquals(10, it.getLong(0)); assertEquals(1, it.getLong(1)); assertEquals(4, it.getLong(2))
            assertTrue(it.step()); assertEquals(20, it.getLong(0)); assertEquals(2, it.getLong(1)); assertEquals(24, it.getLong(2))
            assertFalse(it.step())
        }
        connection.prepare("PRAGMA foreign_key_check").use { assertFalse(it.step(), "No broken foreign keys") }
        connection.close()
    }

    /** End-to-end: a version 1 database with data goes through every migration to version 4. */
    @Test
    fun migrateAll_from1To4() = runTest {
        helper.createDatabase(1).apply {
            insertVersion1Recipe(this)
            close()
        }

        val connection = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))

        connection.querySingleRow(
            "SELECT r.name, r.image_url, r.review_count, d.id, d.servings FROM recipes r " +
                "JOIN recipe_details d ON d.recipe_id = r.id WHERE r.id = 1"
        ) {
            assertEquals("Classic Margherita Pizza", getText(0))
            assertEquals("https://cdn.dummyjson.com/recipe-images/1.webp", getText(1))
            assertEquals(0, getLong(2))
            assertEquals(10, getLong(3))
            assertEquals(4, getLong(4))
        }
        connection.querySingleRow("SELECT group_concat(meal_type, '|') FROM (SELECT meal_type FROM recipe_meal_types WHERE recipe_id = 1 ORDER BY meal_type)") {
            assertEquals("Dinner|Lunch", getText(0))
        }
        connection.querySingleRow("SELECT COUNT(*) FROM ingredients WHERE recipe_id = 1") { assertEquals(2, getLong(0)) }
        connection.close()
    }

    /**
     * Opens a version 1 file exactly like the app does (getRoomDatabase) and reads it through the DAO:
     * fails if the manual migration is not registered. "Data created in version 1 is visible in version 4."
     */
    @Test
    fun appConfiguration_opensVersion1Database() = runTest {
        helper.createDatabase(1).apply {
            insertVersion1Recipe(this)
            close()
        }

        val db = getRoomDatabase(Room.databaseBuilder<RecipesDatabase>(name = databasePath.toString()))
        val saved = db.recipeDao().observeSavedRecipes().first().single()
        assertEquals("Classic Margherita Pizza", saved.recipe.name)
        assertEquals(0, saved.recipe.reviewCount)
        assertEquals(15, saved.details?.cookTimeMinutes)
        assertEquals(listOf("Pizza dough", "Tomato sauce"), saved.ingredients.sortedBy { it.position }.map { it.name })
        assertEquals(setOf("Dinner", "Lunch"), saved.mealTypes.map { it.mealType }.toSet())
        db.close()
    }
}

/** A recipe with its details and two ingredients, written with the SQL of schema version 1. */
internal fun insertVersion1Recipe(connection: SQLiteConnection) {
    connection.execSQL(
        "INSERT INTO recipes (id, name, cuisine, difficulty, image, rating, saved_at) " +
            "VALUES (1, 'Classic Margherita Pizza', 'Italian', 'Easy', 'https://cdn.dummyjson.com/recipe-images/1.webp', 4.6, 100)"
    )
    connection.execSQL(
        "INSERT INTO recipe_details (id, recipe_id, prep_time_minutes, cook_time_minutes, servings, calories_per_serving, meal_types) " +
            "VALUES (10, 1, 20, 15, 4, 300, 'Dinner, Lunch')"
    )
    connection.execSQL("INSERT INTO ingredients (id, recipe_id, position, name) VALUES (100, 1, 0, 'Pizza dough')")
    connection.execSQL("INSERT INTO ingredients (id, recipe_id, position, name) VALUES (101, 1, 1, 'Tomato sauce')")
}

internal fun SQLiteConnection.querySingleRow(sql: String, block: SQLiteStatement.() -> Unit) {
    prepare(sql).use { statement ->
        assertTrue(statement.step(), "Expected a row for: $sql")
        statement.block()
    }
}
