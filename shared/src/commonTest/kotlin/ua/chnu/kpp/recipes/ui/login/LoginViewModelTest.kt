package ua.chnu.kpp.recipes.ui.login

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ua.chnu.kpp.recipes.domain.auth.SignInUseCase
import ua.chnu.kpp.recipes.domain.common.DataError
import ua.chnu.kpp.recipes.domain.common.Result
import ua.chnu.kpp.recipes.testing.FakeAuthRepository
import ua.chnu.kpp.recipes.testing.MainDispatcherTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LoginViewModelTest : MainDispatcherTest() {

    private val repository = FakeAuthRepository()
    private val viewModel = LoginViewModel(SignInUseCase(repository))

    private fun fill(username: String, password: String) {
        viewModel.onIntent(LoginIntent.UsernameChanged(username))
        viewModel.onIntent(LoginIntent.PasswordChanged(password))
    }

    @Test
    fun errorsAreNotShown_whileTypingBeforeSubmit() {
        fill("ab", "123")

        assertNull(viewModel.state.value.usernameError)
        assertNull(viewModel.state.value.passwordError)
    }

    @Test
    fun submitEmptyForm_showsErrors_andFocusesUsername() = runTest {
        viewModel.onIntent(LoginIntent.Submit)

        assertEquals(UsernameError.EMPTY, viewModel.state.value.usernameError)
        assertEquals(PasswordError.EMPTY, viewModel.state.value.passwordError)
        assertEquals(LoginEffect.FocusField(LoginField.USERNAME), viewModel.effects.first())
        assertTrue(repository.signInCalls.isEmpty())
    }

    @Test
    fun shortPassword_focusesPasswordField() = runTest {
        fill("emilys", "123")

        viewModel.onIntent(LoginIntent.Submit)

        assertNull(viewModel.state.value.usernameError)
        assertEquals(PasswordError.TOO_SHORT, viewModel.state.value.passwordError)
        assertEquals(LoginEffect.FocusField(LoginField.PASSWORD), viewModel.effects.first())
    }

    @Test
    fun shownError_isRevalidatedWhileTyping() {
        viewModel.onIntent(LoginIntent.Submit)
        assertEquals(UsernameError.EMPTY, viewModel.state.value.usernameError)

        viewModel.onIntent(LoginIntent.UsernameChanged("e"))
        assertEquals(UsernameError.TOO_SHORT, viewModel.state.value.usernameError)

        viewModel.onIntent(LoginIntent.UsernameChanged("emilys"))
        assertNull(viewModel.state.value.usernameError)
    }

    @Test
    fun validForm_signsIn_andNavigatesHome() = runTest {
        fill(" emilys ", "emilyspass")

        viewModel.onIntent(LoginIntent.Submit)

        assertEquals(LoginEffect.NavigateToHome, viewModel.effects.first())
        assertEquals(listOf("emilys" to "emilyspass"), repository.signInCalls) // username is trimmed
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun wrongPassword_showsInvalidCredentialsError() = runTest {
        repository.signInResult = Result.Failure(DataError.InvalidCredentials)
        fill("emilys", "wrongpass")

        viewModel.onIntent(LoginIntent.Submit)

        assertEquals(LoginEffect.ShowError(LoginFailure.INVALID_CREDENTIALS), viewModel.effects.first())
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun noInternet_showsNoConnectionError() = runTest {
        repository.signInResult = Result.Failure(DataError.Network)
        fill("emilys", "emilyspass")

        viewModel.onIntent(LoginIntent.Submit)

        assertEquals(LoginEffect.ShowError(LoginFailure.NO_CONNECTION), viewModel.effects.first())
    }

    @Test
    fun togglePasswordVisibility() {
        assertFalse(viewModel.state.value.isPasswordVisible)
        viewModel.onIntent(LoginIntent.TogglePasswordVisibility)
        assertTrue(viewModel.state.value.isPasswordVisible)
        viewModel.onIntent(LoginIntent.TogglePasswordVisibility)
        assertFalse(viewModel.state.value.isPasswordVisible)
    }
}
