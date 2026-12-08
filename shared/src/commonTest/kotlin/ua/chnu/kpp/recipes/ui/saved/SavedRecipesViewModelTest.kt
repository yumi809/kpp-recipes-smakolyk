package ua.chnu.kpp.recipes.ui.saved

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import ua.chnu.kpp.recipes.domain.recipes.ObserveSavedRecipesUseCase
import ua.chnu.kpp.recipes.domain.recipes.RemoveSavedRecipeUseCase
import ua.chnu.kpp.recipes.testing.FakeSavedRecipesRepository
import ua.chnu.kpp.recipes.testing.MainDispatcherTest
import ua.chnu.kpp.recipes.testing.testRecipe
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SavedRecipesViewModelTest : MainDispatcherTest() {

    private val repository = FakeSavedRecipesRepository(listOf(testRecipe(id = 1), testRecipe(id = 2)))

    private fun TestScope.createViewModel(): SavedRecipesViewModel {
        val viewModel = SavedRecipesViewModel(
            observeSaved = ObserveSavedRecipesUseCase(repository),
            removeSaved = RemoveSavedRecipeUseCase(repository),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        return viewModel
    }

    @Test
    fun initialState_isLoading() {
        val viewModel = SavedRecipesViewModel(ObserveSavedRecipesUseCase(repository), RemoveSavedRecipeUseCase(repository))

        assertTrue(viewModel.state.value.isLoading) // nobody collects yet, the database was not queried
    }

    @Test
    fun showsRecipesFromTheDatabase() = runTest {
        val viewModel = createViewModel()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals(listOf(1L, 2L), viewModel.state.value.recipes.map { it.id })
    }

    @Test
    fun remove_deletesRecipe_andUpdatesTheList() = runTest {
        val viewModel = createViewModel()

        viewModel.onIntent(SavedIntent.Remove(1))

        assertEquals(listOf(2L), viewModel.state.value.recipes.map { it.id })
        assertEquals(setOf(2L), repository.saved.value.keys)
    }

    @Test
    fun recipeSavedOnTheFirstTab_appearsInTheList() = runTest {
        val viewModel = createViewModel()

        repository.save(testRecipe(id = 3, name = "New"))

        assertEquals("New", viewModel.state.value.recipes.last().name)
    }
}
