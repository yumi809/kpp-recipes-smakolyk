package ua.chnu.kpp.recipes.data.local.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey

/**
 * Lab 10, version 4: meal types moved out of `recipe_details.meal_types` ("Dinner, Lunch")
 * into their own table — one row per meal type, one-to-many with [RecipeEntity].
 * The composite primary key starts with `recipe_id`, so it also serves as the index of the foreign key.
 */
@Entity(
    tableName = "recipe_meal_types",
    primaryKeys = ["recipe_id", "meal_type"],
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipe_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class RecipeMealTypeEntity(
    @ColumnInfo(name = "recipe_id") val recipeId: Long,
    @ColumnInfo(name = "meal_type") val mealType: String,
)
