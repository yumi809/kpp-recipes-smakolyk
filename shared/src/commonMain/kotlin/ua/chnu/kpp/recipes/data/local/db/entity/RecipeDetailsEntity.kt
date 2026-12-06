package ua.chnu.kpp.recipes.data.local.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Entity2 — cooking details of a recipe (table `recipe_details`), one-to-one with [RecipeEntity]:
 * the unique index on `recipe_id` allows at most one row per recipe.
 *
 * Lab 10, version 4: the list column `meal_types` ("Dinner, Lunch") was moved to the table
 * `recipe_meal_types` by the manual migration MIGRATION_3_4; this table was recreated without it.
 */
@Entity(
    tableName = "recipe_details",
    indices = [Index(value = ["recipe_id"], unique = true)],
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipe_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class RecipeDetailsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "recipe_id") val recipeId: Long,
    @ColumnInfo(name = "prep_time_minutes") val prepTimeMinutes: Int,
    @ColumnInfo(name = "cook_time_minutes") val cookTimeMinutes: Int,
    val servings: Int,
    @ColumnInfo(name = "calories_per_serving") val caloriesPerServing: Int,
)
