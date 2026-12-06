package ua.chnu.kpp.recipes.data.recipes

import ua.chnu.kpp.recipes.data.local.db.entity.IngredientEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeDetailsEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeMealTypeEntity
import ua.chnu.kpp.recipes.data.local.db.relation.SavedRecipeRelation
import ua.chnu.kpp.recipes.data.remote.dto.RecipeDto
import ua.chnu.kpp.recipes.domain.recipes.Recipe

internal fun RecipeDto.toDomain() = Recipe(
    id = id,
    name = name,
    cuisine = cuisine,
    difficulty = difficulty,
    imageUrl = image,
    rating = rating,
    reviewCount = reviewCount,
    prepTimeMinutes = prepTimeMinutes,
    cookTimeMinutes = cookTimeMinutes,
    servings = servings,
    caloriesPerServing = caloriesPerServing,
    mealTypes = mealType,
    ingredients = ingredients,
)

internal fun Recipe.toEntity(savedAt: Long) = RecipeEntity(
    id = id,
    name = name,
    cuisine = cuisine,
    difficulty = difficulty,
    imageUrl = imageUrl,
    rating = rating,
    savedAt = savedAt,
    reviewCount = reviewCount,
)

internal fun Recipe.toDetailsEntity() = RecipeDetailsEntity(
    recipeId = id,
    prepTimeMinutes = prepTimeMinutes,
    cookTimeMinutes = cookTimeMinutes,
    servings = servings,
    caloriesPerServing = caloriesPerServing,
)

internal fun Recipe.toMealTypeEntities() =
    mealTypes.distinct().map { RecipeMealTypeEntity(recipeId = id, mealType = it) }

internal fun Recipe.toIngredientEntities() =
    ingredients.mapIndexed { index, name -> IngredientEntity(recipeId = id, position = index, name = name) }

internal fun SavedRecipeRelation.toDomain() = Recipe(
    id = recipe.id,
    name = recipe.name,
    cuisine = recipe.cuisine,
    difficulty = recipe.difficulty,
    imageUrl = recipe.imageUrl,
    rating = recipe.rating,
    reviewCount = recipe.reviewCount,
    prepTimeMinutes = details?.prepTimeMinutes ?: 0,
    cookTimeMinutes = details?.cookTimeMinutes ?: 0,
    servings = details?.servings ?: 0,
    caloriesPerServing = details?.caloriesPerServing ?: 0,
    mealTypes = mealTypes.map { it.mealType }.sorted(),
    ingredients = ingredients.sortedBy { it.position }.map { it.name },
)
