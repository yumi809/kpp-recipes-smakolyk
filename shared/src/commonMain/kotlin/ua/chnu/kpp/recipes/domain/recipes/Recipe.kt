package ua.chnu.kpp.recipes.domain.recipes

/** Recipe as the UI sees it; independent from DTOs and Room entities. */
data class Recipe(
    val id: Long,
    val name: String,
    val cuisine: String,
    val difficulty: String,
    val imageUrl: String,
    val rating: Double,
    val reviewCount: Int = 0,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val servings: Int,
    val caloriesPerServing: Int,
    val mealTypes: List<String>,
    val ingredients: List<String>,
) {
    val totalTimeMinutes: Int get() = prepTimeMinutes + cookTimeMinutes
}
