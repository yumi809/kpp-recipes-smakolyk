package ua.chnu.kpp.recipes.data.local.db

import androidx.room3.RenameColumn
import androidx.room3.migration.AutoMigrationSpec

/**
 * 2 -> 3: a rename looks like "drop column + add column" to Room, so the automatic migration needs a hint.
 * Without this spec the build fails with "AutoMigration Failure: Please declare an interface extending
 * 'AutoMigrationSpec', and annotate with the @RenameColumn or @DeleteColumn annotation...".
 */
@RenameColumn(tableName = "recipes", fromColumnName = "image", toColumnName = "image_url")
class Migration2To3 : AutoMigrationSpec
