package ua.chnu.kpp.recipes.testing

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import ua.chnu.kpp.recipes.domain.auth.AuthRepository
import ua.chnu.kpp.recipes.domain.auth.UserProfile
import ua.chnu.kpp.recipes.domain.common.Result
import ua.chnu.kpp.recipes.domain.onboarding.OnboardingRepository
import ua.chnu.kpp.recipes.domain.recipes.Recipe
import ua.chnu.kpp.recipes.domain.recipes.RecipesRepository
import ua.chnu.kpp.recipes.domain.recipes.SavedRecipesRepository

/** Test data shared by the unit tests. */
fun testRecipe(
    id: Long = 1,
    name: String = "Recipe $id",
    mealTypes: List<String> = listOf("Dinner"),
    ingredients: List<String> = listOf("Salt", "Water"),
) = Recipe(
    id = id,
    name = name,
    cuisine = "Italian",
    difficulty = "Easy",
    imageUrl = "https://cdn.dummyjson.com/recipe-images/$id.webp",
    rating = 4.6,
    reviewCount = 12,
    prepTimeMinutes = 10,
    cookTimeMinutes = 20,
    servings = 4,
    caloriesPerServing = 300,
    mealTypes = mealTypes,
    ingredients = ingredients,
)

val testUser = UserProfile(
    id = 1, username = "emilys", firstName = "Emily", lastName = "Johnson",
    email = "emily.johnson@x.dummyjson.com", avatarUrl = "https://dummyjson.com/icon/emilys/128",
)

/** Network repository: returns the queued results one by one, the last one repeats. */
class FakeRecipesRepository(vararg results: Result<List<Recipe>>) : RecipesRepository {
    private val queue = ArrayDeque(results.toList())
    var calls = 0
        private set

    /** When set, the "request" hangs until the test completes it (to check the loading state). */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun getRecipes(): Result<List<Recipe>> {
        calls++
        gate?.await()
        return if (queue.size > 1) queue.removeFirst() else queue.first()
    }
}

/** In-memory replacement of the Room repository; flows update like Room's observable queries. */
class FakeSavedRecipesRepository(initial: List<Recipe> = emptyList()) : SavedRecipesRepository {
    val saved = MutableStateFlow(initial.associateBy { it.id })

    override fun observeSaved(): Flow<List<Recipe>> = saved.map { it.values.toList() }
    override fun observeSavedIds(): Flow<Set<Long>> = saved.map { it.keys }
    override suspend fun isSaved(id: Long) = id in saved.value
    override suspend fun save(recipe: Recipe) { saved.value = saved.value + (recipe.id to recipe) }
    override suspend fun remove(id: Long) { saved.value = saved.value - id }
}

class FakeAuthRepository(
    var signInResult: Result<UserProfile> = Result.Success(testUser),
    var currentUserResult: Result<UserProfile> = Result.Success(testUser),
    var hasSession: Boolean = false,
) : AuthRepository {
    val signInCalls = mutableListOf<Pair<String, String>>()
    var signOutCalls = 0
        private set
    val expired = MutableSharedFlow<Unit>()

    override suspend fun signIn(username: String, password: String): Result<UserProfile> {
        signInCalls += username to password
        return signInResult
    }

    override suspend fun hasSession(): Boolean = hasSession
    override suspend fun currentUser(): Result<UserProfile> = currentUserResult
    override suspend fun signOut() { signOutCalls++; hasSession = false }
    override val sessionExpired: Flow<Unit> get() = expired
}

class FakeOnboardingRepository(var passed: Boolean = false) : OnboardingRepository {
    override fun isOnboardingPassed(): Boolean = passed
    override fun setOnboardingPassed(passed: Boolean) { this.passed = passed }
}
