package ua.chnu.kpp.recipes.di

import com.russhwolf.settings.Settings
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import ua.chnu.kpp.recipes.AppViewModel
import ua.chnu.kpp.recipes.data.auth.AuthApi
import ua.chnu.kpp.recipes.data.auth.KSafeTokenStorage
import ua.chnu.kpp.recipes.data.auth.RemoteAuthRepository
import ua.chnu.kpp.recipes.data.auth.SessionEvents
import ua.chnu.kpp.recipes.data.auth.TokenStorage
import ua.chnu.kpp.recipes.data.local.SettingsOnboardingRepository
import ua.chnu.kpp.recipes.data.local.db.RecipesDatabase
import ua.chnu.kpp.recipes.data.local.db.getRoomDatabase
import ua.chnu.kpp.recipes.data.recipes.RemoteRecipesRepository
import ua.chnu.kpp.recipes.data.recipes.RoomSavedRecipesRepository
import ua.chnu.kpp.recipes.data.remote.RecipesApi
import ua.chnu.kpp.recipes.data.remote.createHttpClient
import ua.chnu.kpp.recipes.domain.auth.AuthRepository
import ua.chnu.kpp.recipes.domain.auth.GetCurrentUserUseCase
import ua.chnu.kpp.recipes.domain.auth.IsUserSignedInUseCase
import ua.chnu.kpp.recipes.domain.auth.ObserveSessionExpiredUseCase
import ua.chnu.kpp.recipes.domain.auth.SignInUseCase
import ua.chnu.kpp.recipes.domain.auth.SignOutUseCase
import ua.chnu.kpp.recipes.domain.onboarding.CompleteOnboardingUseCase
import ua.chnu.kpp.recipes.domain.onboarding.IsOnboardingPassedUseCase
import ua.chnu.kpp.recipes.domain.onboarding.OnboardingRepository
import ua.chnu.kpp.recipes.domain.recipes.GetRecipesUseCase
import ua.chnu.kpp.recipes.domain.recipes.ObserveSavedRecipeIdsUseCase
import ua.chnu.kpp.recipes.domain.recipes.ObserveSavedRecipesUseCase
import ua.chnu.kpp.recipes.domain.recipes.RecipesRepository
import ua.chnu.kpp.recipes.domain.recipes.RemoveSavedRecipeUseCase
import ua.chnu.kpp.recipes.domain.recipes.SavedRecipesRepository
import ua.chnu.kpp.recipes.domain.recipes.ToggleSavedRecipeUseCase
import ua.chnu.kpp.recipes.ui.home.HomeViewModel
import ua.chnu.kpp.recipes.ui.login.LoginViewModel
import ua.chnu.kpp.recipes.ui.onboarding.OnboardingViewModel
import ua.chnu.kpp.recipes.ui.recipes.RecipesViewModel
import ua.chnu.kpp.recipes.ui.saved.SavedRecipesViewModel

val dataModule = module {
    includes(platformModule)
    single<Settings> { Settings() }
    singleOf(::SettingsOnboardingRepository) { bind<OnboardingRepository>() }

    singleOf(::KSafeTokenStorage) { bind<TokenStorage>() }
    singleOf(::SessionEvents)
    single { createHttpClient(tokenStorage = get(), sessionEvents = get()) }
    singleOf(::AuthApi)
    singleOf(::RemoteAuthRepository) { bind<AuthRepository>() }

    // Lab 9: one database instance for the whole app; the builder comes from platformModule
    single { getRoomDatabase(get()) }
    single { get<RecipesDatabase>().recipeDao() }
    single { get<RecipesDatabase>().recipeDetailsDao() }
    single { get<RecipesDatabase>().ingredientDao() }
    singleOf(::RecipesApi)
    singleOf(::RemoteRecipesRepository) { bind<RecipesRepository>() }
    single<SavedRecipesRepository> { RoomSavedRecipesRepository(recipeDao = get()) }
}

val domainModule = module {
    factoryOf(::CompleteOnboardingUseCase)
    factoryOf(::IsOnboardingPassedUseCase)
    factoryOf(::SignInUseCase)
    factoryOf(::IsUserSignedInUseCase)
    factoryOf(::GetCurrentUserUseCase)
    factoryOf(::SignOutUseCase)
    factoryOf(::ObserveSessionExpiredUseCase)
    factoryOf(::GetRecipesUseCase)
    factoryOf(::ObserveSavedRecipesUseCase)
    factoryOf(::ObserveSavedRecipeIdsUseCase)
    factoryOf(::ToggleSavedRecipeUseCase)
    factoryOf(::RemoveSavedRecipeUseCase)
}

val presentationModule = module {
    viewModelOf(::AppViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModelOf(::LoginViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::RecipesViewModel)
    viewModelOf(::SavedRecipesViewModel)
}

val appModule = module {
    includes(dataModule, domainModule, presentationModule)
}
