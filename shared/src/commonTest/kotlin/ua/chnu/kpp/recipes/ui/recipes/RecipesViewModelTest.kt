package ua.chnu.kpp.recipes.ui.recipes

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import ua.chnu.kpp.recipes.domain.common.DataError
import ua.chnu.kpp.recipes.domain.common.Result
import ua.chnu.kpp.recipes.domain.recipes.GetRecipesUseCase
import ua.chnu.kpp.recipes.domain.recipes.ObserveSavedRecipeIdsUseCase
import ua.chnu.kpp.recipes.domain.recipes.ToggleSavedRecipeUseCase
import ua.chnu.kpp.recipes.testing.FakeRecipesRepository
import ua.chnu.kpp.recipes.testing.FakeSavedRecipesRepository
import ua.chnu.kpp.recipes.testing.MainDispatcherTest
import ua.chnu.kpp.recipes.testing.testRecipe
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RecipesViewModelTest : MainDispatcherTest() {

    private val pizza = testRecipe(id = 1, name = "Pizza")
    private val soup = testRecipe(id = 2, name = "Soup")

    private val saved = FakeSavedRecipesRepository()

    private fun TestScope.createViewModel(network: FakeRecipesRepository): RecipesViewModel {
        val viewModel = RecipesViewModel(
            getRecipes = GetRecipesUseCase(network),
            observeSavedIds = ObserveSavedRecipeIdsUseCase(saved),
            toggleSaved = ToggleSavedRecipeUseCase(saved),
        )
        // state uses WhileSubscribed, so somebody has to collect it (the screen does it in the app)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        return viewModel
    }

    @Test
    fun showsLoading_untilTheResponseArrives() = runTest {
        val network = FakeRecipesRepository(Result.Success(listOf(pizza)))
        val gate = CompletableDeferred<Unit>().also { network.gate = it }
        val viewModel = createViewModel(network)

        assertTrue(viewModel.state.value.isLoading)

        gate.complete(Unit)
        assertFalse(viewModel.state.value.isLoading)
        assertEquals(listOf("Pizza"), viewModel.state.value.items.map { it.recipe.name })
    }

    @Test
    fun loadedList_marksRecipesThatAreInTheDatabase() = runTest {
        saved.save(soup)
        val viewModel = createViewModel(FakeRecipesRepository(Result.Success(listOf(pizza, soup))))

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertFalse(state.hasError)
        assertEquals(listOf(false, true), state.items.map { it.isSaved })
    }

    @Test
    fun error_thenRetry_loadsTheList() = runTest {
        val network = FakeRecipesRepository(Result.Failure(DataError.Network), Result.Success(listOf(pizza)))
        val viewModel = createViewModel(network)

        assertTrue(viewModel.state.value.hasError)

        viewModel.onIntent(RecipesIntent.Retry)

        assertFalse(viewModel.state.value.hasError)
        assertEquals(listOf(pizza), viewModel.state.value.items.map { it.recipe })
        assertEquals(2, network.calls)
    }

    @Test
    fun toggle_savesRecipe_andSendsSavedEffect() = runTest {
        val viewModel = createViewModel(FakeRecipesRepository(Result.Success(listOf(pizza))))

        viewModel.onIntent(RecipesIntent.ToggleSaved(pizza))

        assertEquals(RecipesEffect.Saved("Pizza"), viewModel.effects.first())
        assertTrue(viewModel.state.value.items.single().isSaved)
        assertEquals(setOf(1L), saved.saved.value.keys)
    }

    @Test
    fun secondToggle_removesRecipe_andSendsRemovedEffect() = runTest {
        saved.save(pizza)
        val viewModel = createViewModel(FakeRecipesRepository(Result.Success(listOf(pizza))))

        viewModel.onIntent(RecipesIntent.ToggleSaved(pizza))

        assertEquals(RecipesEffect.Removed("Pizza"), viewModel.effects.first())
        assertFalse(viewModel.state.value.items.single().isSaved)
        assertTrue(saved.saved.value.isEmpty())
    }

    @Test
    fun removingOnTheSavedTab_updatesTheBookmark() = runTest {
        saved.save(pizza)
        val viewModel = createViewModel(FakeRecipesRepository(Result.Success(listOf(pizza))))
        assertTrue(viewModel.state.value.items.single().isSaved)

        saved.remove(pizza.id) // the same database is changed from the other tab

        assertFalse(viewModel.state.value.items.single().isSaved)
    }
}
