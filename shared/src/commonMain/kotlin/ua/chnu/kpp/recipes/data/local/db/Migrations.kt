package ua.chnu.kpp.recipes.data.local.db

import androidx.room3.RenameColumn
import androidx.room3.migration.AutoMigrationSpec
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * 2 -> 3: a rename looks like "drop column + add column" to Room, so the automatic migration needs a hint.
 * Without this spec the build fails with "AutoMigration Failure: Please declare an interface extending
 * 'AutoMigrationSpec', and annotate with the @RenameColumn or @DeleteColumn annotation...".
 */
@RenameColumn(tableName = "recipes", fromColumnName = "image", toColumnName = "image_url")
class Migration2To3 : AutoMigrationSpec

/**
 * 3 -> 4: `recipe_details.meal_types` ("Dinner, Lunch") is moved to the new table `recipe_meal_types`
 * (one row per meal type) and `recipe_details` is recreated without that column.
 *
 * Room cannot know how to split the text, so this migration is written by hand. The CREATE statements
 * are copied from schemas/.../4.json and must not depend on constants of the app code, which change later.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        // 1. the new table for the moved data (SQL from 4.json)
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `recipe_meal_types` (`recipe_id` INTEGER NOT NULL, `meal_type` TEXT NOT NULL, " +
                "PRIMARY KEY(`recipe_id`, `meal_type`), FOREIGN KEY(`recipe_id`) REFERENCES `recipes`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        // 2. data transformation: split "Dinner, Lunch" into rows with a recursive CTE.
        //    `rest` always ends with ',' so every item is cut off by instr(rest, ',').
        connection.execSQL(
            """
            INSERT OR IGNORE INTO `recipe_meal_types` (`recipe_id`, `meal_type`)
            WITH RECURSIVE split(recipe_id, item, rest) AS (
                SELECT `recipe_id`, '', `meal_types` || ',' FROM `recipe_details`
                UNION ALL
                SELECT recipe_id,
                       TRIM(substr(rest, 1, instr(rest, ',') - 1)),
                       substr(rest, instr(rest, ',') + 1)
                FROM split WHERE rest <> ''
            )
            SELECT recipe_id, item FROM split WHERE item <> ''
            """.trimIndent()
        )
        // 3. recreate recipe_details without meal_types: new table -> INSERT ... SELECT -> DROP -> RENAME -> indices.
        //    The ids are copied, so the rows keep their primary keys and their recipe_id links.
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `_new_recipe_details` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`recipe_id` INTEGER NOT NULL, `prep_time_minutes` INTEGER NOT NULL, `cook_time_minutes` INTEGER NOT NULL, " +
                "`servings` INTEGER NOT NULL, `calories_per_serving` INTEGER NOT NULL, " +
                "FOREIGN KEY(`recipe_id`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL(
            "INSERT INTO `_new_recipe_details` (`id`, `recipe_id`, `prep_time_minutes`, `cook_time_minutes`, `servings`, `calories_per_serving`) " +
                "SELECT `id`, `recipe_id`, `prep_time_minutes`, `cook_time_minutes`, `servings`, `calories_per_serving` FROM `recipe_details`"
        )
        connection.execSQL("DROP TABLE `recipe_details`")
        connection.execSQL("ALTER TABLE `_new_recipe_details` RENAME TO `recipe_details`")
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_recipe_details_recipe_id` ON `recipe_details` (`recipe_id`)"
        )
    }
}
