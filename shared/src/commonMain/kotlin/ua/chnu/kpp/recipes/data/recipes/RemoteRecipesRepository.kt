package ua.chnu.kpp.recipes.data.recipes

import ua.chnu.kpp.recipes.data.remote.RecipesApi
import ua.chnu.kpp.recipes.domain.common.Result
import ua.chnu.kpp.recipes.domain.common.map
import ua.chnu.kpp.recipes.domain.recipes.Recipe
import ua.chnu.kpp.recipes.domain.recipes.RecipesRepository

internal class RemoteRecipesRepository(private val api: RecipesApi) : RecipesRepository {
    override suspend fun getRecipes(): Result<List<Recipe>> =
        api.getRecipes().map { response -> response.recipes.map { it.toDomain() } }
}
