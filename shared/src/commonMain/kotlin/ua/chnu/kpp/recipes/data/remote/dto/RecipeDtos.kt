package ua.chnu.kpp.recipes.data.remote.dto

import kotlinx.serialization.Serializable

/** Response of `GET /recipes` (dummyjson). */
@Serializable
internal data class RecipesResponseDto(
    val recipes: List<RecipeDto> = emptyList(),
    val total: Int = 0,
    val skip: Int = 0,
    val limit: Int = 0,
)

/** One recipe exactly as the API returns it; the database schema is designed from this structure. */
@Serializable
internal data class RecipeDto(
    val id: Long,
    val name: String,
    val ingredients: List<String> = emptyList(),
    val instructions: List<String> = emptyList(),
    val prepTimeMinutes: Int = 0,
    val cookTimeMinutes: Int = 0,
    val servings: Int = 0,
    val difficulty: String = "",
    val cuisine: String = "",
    val caloriesPerServing: Int = 0,
    val tags: List<String> = emptyList(),
    val userId: Long = 0,
    val image: String = "",
    val rating: Double = 0.0,
    val reviewCount: Int = 0,
    val mealType: List<String> = emptyList(),
)
