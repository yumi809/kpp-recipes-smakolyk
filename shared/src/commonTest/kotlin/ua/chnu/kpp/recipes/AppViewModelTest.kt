package ua.chnu.kpp.recipes

import ua.chnu.kpp.recipes.domain.auth.IsUserSignedInUseCase
import ua.chnu.kpp.recipes.domain.auth.ObserveSessionExpiredUseCase
import ua.chnu.kpp.recipes.domain.onboarding.IsOnboardingPassedUseCase
import ua.chnu.kpp.recipes.navigation.Route
import ua.chnu.kpp.recipes.testing.FakeAuthRepository
import ua.chnu.kpp.recipes.testing.FakeOnboardingRepository
import ua.chnu.kpp.recipes.testing.MainDispatcherTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AppViewModelTest : MainDispatcherTest() {

    private fun startDestination(onboardingPassed: Boolean, signedIn: Boolean): Route? {
        val auth = FakeAuthRepository(hasSession = signedIn)
        val viewModel = AppViewModel(
            isOnboardingPassed = IsOnboardingPassedUseCase(FakeOnboardingRepository(onboardingPassed)),
            isUserSignedIn = IsUserSignedInUseCase(auth),
            observeSessionExpired = ObserveSessionExpiredUseCase(auth),
        )
        return viewModel.startDestination.value
    }

    @Test
    fun firstLaunch_opensOnboarding() = assertEquals(Route.Onboarding, startDestination(onboardingPassed = false, signedIn = false))

    @Test
    fun onboardingPassed_noSession_opensLogin() = assertEquals(Route.Login, startDestination(onboardingPassed = true, signedIn = false))

    @Test
    fun onboardingPassed_withSession_opensHome() = assertEquals(Route.Home, startDestination(onboardingPassed = true, signedIn = true))
}
