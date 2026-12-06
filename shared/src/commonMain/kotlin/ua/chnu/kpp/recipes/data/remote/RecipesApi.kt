package ua.chnu.kpp.recipes.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import ua.chnu.kpp.recipes.data.remote.dto.RecipesResponseDto
import ua.chnu.kpp.recipes.domain.common.Result

internal class RecipesApi(private val client: HttpClient) {

    /** `GET /recipes?limit=..` — the list shown on the first tab. */
    suspend fun getRecipes(limit: Int = ApiConfig.RECIPES_PAGE_SIZE): Result<RecipesResponseDto> = safeCall {
        client.get(ApiConfig.BASE_URL + ApiConfig.RECIPES_PATH) {
            parameter("limit", limit)
        }
    }
}
