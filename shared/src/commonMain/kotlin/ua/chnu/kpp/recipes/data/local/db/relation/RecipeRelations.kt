package ua.chnu.kpp.recipes.data.local.db.relation

import androidx.room3.Embedded
import androidx.room3.Relation
import ua.chnu.kpp.recipes.data.local.db.entity.IngredientEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeDetailsEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeMealTypeEntity

/** 1:1 — a recipe with its details (null if the details row is missing). */
data class RecipeWithDetails(
    @Embedded val recipe: RecipeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["recipe_id"])
    val details: RecipeDetailsEntity?,
)

/** 1:N — a recipe with the list of its ingredients. */
data class RecipeWithIngredients(
    @Embedded val recipe: RecipeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["recipe_id"])
    val ingredients: List<IngredientEntity>,
)

/** Everything the "Saved" tab shows: details (1:1), ingredients and meal types (1:N) in one object. */
data class SavedRecipeRelation(
    @Embedded val recipe: RecipeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["recipe_id"])
    val details: RecipeDetailsEntity?,
    @Relation(parentColumns = ["id"], entityColumns = ["recipe_id"])
    val ingredients: List<IngredientEntity>,
    @Relation(parentColumns = ["id"], entityColumns = ["recipe_id"])
    val mealTypes: List<RecipeMealTypeEntity>,
)
