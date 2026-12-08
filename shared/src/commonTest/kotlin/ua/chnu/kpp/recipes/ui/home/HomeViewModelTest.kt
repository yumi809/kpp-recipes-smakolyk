package ua.chnu.kpp.recipes.ui.home

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ua.chnu.kpp.recipes.domain.auth.GetCurrentUserUseCase
import ua.chnu.kpp.recipes.domain.auth.SignOutUseCase
import ua.chnu.kpp.recipes.domain.common.DataError
import ua.chnu.kpp.recipes.domain.common.Result
import ua.chnu.kpp.recipes.testing.FakeAuthRepository
import ua.chnu.kpp.recipes.testing.MainDispatcherTest
import ua.chnu.kpp.recipes.testing.testUser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeViewModelTest : MainDispatcherTest() {

    private val repository = FakeAuthRepository(hasSession = true)

    private fun createViewModel() = HomeViewModel(GetCurrentUserUseCase(repository), SignOutUseCase(repository))

    @Test
    fun loadsCurrentUser() {
        val viewModel = createViewModel()

        assertEquals(HomeState(isLoading = false, user = testUser), viewModel.state.value)
    }

    @Test
    fun error_thenRetry_loadsUser() {
        repository.currentUserResult = Result.Failure(DataError.Network)
        val viewModel = createViewModel()
        assertTrue(viewModel.state.value.hasError)

        repository.currentUserResult = Result.Success(testUser)
        viewModel.onIntent(HomeIntent.Retry)

        assertFalse(viewModel.state.value.hasError)
        assertEquals(testUser, viewModel.state.value.user)
    }

    @Test
    fun signOut_clearsSession_andSendsEffect() = runTest {
        val viewModel = createViewModel()

        viewModel.onIntent(HomeIntent.SignOut)

        assertEquals(HomeEffect.SignedOut, viewModel.effects.first())
        assertEquals(1, repository.signOutCalls)
        assertFalse(repository.hasSession)
    }
}
