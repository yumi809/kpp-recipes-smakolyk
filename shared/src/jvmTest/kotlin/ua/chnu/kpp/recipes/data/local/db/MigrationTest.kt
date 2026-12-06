package ua.chnu.kpp.recipes.data.local.db

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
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
