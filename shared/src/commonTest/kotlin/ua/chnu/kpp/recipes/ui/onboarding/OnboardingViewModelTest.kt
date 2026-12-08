package ua.chnu.kpp.recipes.ui.onboarding

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ua.chnu.kpp.recipes.domain.onboarding.CompleteOnboardingUseCase
import ua.chnu.kpp.recipes.testing.FakeOnboardingRepository
import ua.chnu.kpp.recipes.testing.MainDispatcherTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OnboardingViewModelTest : MainDispatcherTest() {

    private val repository = FakeOnboardingRepository()
    private val viewModel = OnboardingViewModel(CompleteOnboardingUseCase(repository))

    @Test
    fun startsOnTheFirstPage() {
        assertEquals(0, viewModel.state.value.currentPage)
        assertEquals(4, viewModel.state.value.pageCount)
        assertFalse(viewModel.state.value.isLastPage)
    }

    @Test
    fun next_onFirstPage_scrollsToTheSecond() = runTest {
        viewModel.onIntent(OnboardingIntent.NextClicked)

        assertEquals(OnboardingEffect.ScrollToPage(1), viewModel.effects.first())
        assertFalse(repository.passed)
    }

    @Test
    fun pageSettled_updatesCurrentPage() {
        viewModel.onIntent(OnboardingIntent.PageSettled(2))

        assertEquals(2, viewModel.state.value.currentPage)
    }

    @Test
    fun next_onLastPage_savesFlag_andOpensLogin() = runTest {
        viewModel.onIntent(OnboardingIntent.PageSettled(3))
        assertTrue(viewModel.state.value.isLastPage)

        viewModel.onIntent(OnboardingIntent.NextClicked)

        assertEquals(OnboardingEffect.NavigateToLogin, viewModel.effects.first())
        assertTrue(repository.passed)
    }

    @Test
    fun skip_savesFlag_andOpensLogin() = runTest {
        viewModel.onIntent(OnboardingIntent.SkipClicked)

        assertEquals(OnboardingEffect.NavigateToLogin, viewModel.effects.first())
        assertTrue(repository.passed)
    }
}
