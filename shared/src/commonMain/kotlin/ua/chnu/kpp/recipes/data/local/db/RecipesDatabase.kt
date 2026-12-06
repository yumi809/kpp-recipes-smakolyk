package ua.chnu.kpp.recipes.data.local.db

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import ua.chnu.kpp.recipes.data.local.db.dao.IngredientDao
import ua.chnu.kpp.recipes.data.local.db.dao.RecipeDao
import ua.chnu.kpp.recipes.data.local.db.dao.RecipeDetailsDao
import ua.chnu.kpp.recipes.data.local.db.entity.IngredientEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeDetailsEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeMealTypeEntity

const val DATABASE_FILE_NAME = "smakolyk.db"

@Database(
    entities = [RecipeEntity::class, RecipeDetailsEntity::class, IngredientEntity::class, RecipeMealTypeEntity::class],
    version = 4,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), // + recipes.review_count (default 0)
        AutoMigration(from = 2, to = 3, spec = Migration2To3::class), // recipes.image -> image_url
    ],
)
@ConstructedBy(RecipesDatabaseConstructor::class)
abstract class RecipesDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun recipeDetailsDao(): RecipeDetailsDao
    abstract fun ingredientDao(): IngredientDao
}

// Room's compiler generates the `actual` implementation for every platform.
@Suppress("KotlinNoActualForExpect")
expect object RecipesDatabaseConstructor : RoomDatabaseConstructor<RecipesDatabase> {
    override fun initialize(): RecipesDatabase
}

/** Shared configuration; only the builder (the file location) is platform-specific. */
fun getRoomDatabase(builder: RoomDatabase.Builder<RecipesDatabase>): RecipesDatabase =
    builder
        .addMigrations(MIGRATION_3_4) // automatic migrations need no registration
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
