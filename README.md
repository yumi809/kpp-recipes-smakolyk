# Smakolyk — recipes app (Kotlin Multiplatform, Compose Multiplatform)

Cross-platform recipes client for the open [dummyjson](https://dummyjson.com/docs) API
(Android, iOS, Desktop). Built step by step in labs 4–7 and 9–10 of the "Cross-platform programming" course;
every lab is a separate commit.

## Lab 4 — new KMP project, theme, onboarding pager, localisation

- New KMP project (`androidApp`, `desktopApp`, `iosApp`, `shared`), theme: recipes (dummyjson `/recipes`).
- **Design**: warm "kitchen" palette (paprika / basil / cream), designed with the help of an AI assistant (Claude).
- **Custom theme** (`ui/theme`): light & dark `ColorScheme`, shapes, fonts as Compose resources —
  *Pacifico* for display text and *Nunito* (variable font) for body text (both SIL OFL, from Google Fonts).
- **Kermit** for logging (`Logger.withTag(...)`), **multiplatform-settings** for user settings
  (onboarding-passed flag).
- **Onboarding** with `HorizontalPager` (4 slides with vector illustrations), animated page indicator,
  Skip / Next / Start buttons, page changes observed via `snapshotFlow` and logged.
- **Localisation**: English (`values`) and Ukrainian (`values-uk`).

## Lab 5 — Navigation 3, Koin, MVI for onboarding, login screen

- **Navigation 3** (`navigation/Route.kt`, `App.kt`): serializable `NavKey`s, `NavDisplay`,
  per-destination `ViewModelStore`; onboarding is replaced by login in the back stack.
- **Koin** DI (`di/AppModule.kt`: data / domain / presentation modules, `initKoin()` on every platform).
- **multiplatform-settings** behind `OnboardingRepository` (`data/local/SettingsOnboardingRepository`).
- **Onboarding MVI**: `OnboardingState / OnboardingIntent / OnboardingEffect`, `OnboardingViewModel`;
  use cases `CompleteOnboardingUseCase` (saves result) and `IsOnboardingPassedUseCase`.
- **Main `AppViewModel`** checks onboarding via the use case and picks the start destination.
- **Login screen** design + MVI (`ui/login`): validation of username / password (`LoginValidator`),
  keyboard actions — *Next* on username moves focus to password, *Done* on password = *Sign in* button,
  show/hide password, focus moves to the first invalid field.
- Unit tests: `LoginValidatorTest`, `OnboardingUseCasesTest`.

## Lab 6 — networking (Ktor), secure tokens (KSafe), auto refresh, auth MVI

- **Ktor** client (`data/remote/HttpClientFactory.kt`): JSON, logging (via Kermit), platform engines
  (Android / Darwin / CIO).
- **KSafe** (`data/auth/TokenStorage.kt`): access & refresh tokens are stored encrypted on the device;
  platform `KSafe` instances in `di/PlatformModule.*.kt`.
- **Auth network stack**: DTOs (`data/auth/dto`), `AuthApi` (`/auth/login`, `/auth/me`),
  `RemoteAuthRepository`, domain `AuthRepository` + use cases (`SignInUseCase`, `IsUserSignedInUseCase`,
  `GetCurrentUserUseCase`, `SignOutUseCase`, `ObserveSessionExpiredUseCase`), `Result` with `map`.
- **Automatic token refresh**: Ktor `Auth` bearer plugin — on 401 calls `/auth/refresh`, saves the new pair,
  retries the request; if refresh is rejected the session is cleared and the app returns to login.
  Access token lifetime is 2 minutes (`ApiConfig`) so the refresh is visible in logs.
- **Login MVI → use cases**, error handling: failures are mapped to `LoginFailure` and shown in a
  **snackbar via one-off events** (`LoginEffect.ShowError`).
- **Home screen** (placeholder) with an authorized `/auth/me` call and *Sign out*.
- **Navigation logic** takes both flags into account: onboarding → login → home (`AppViewModel`).
- Tests: `TokenRefreshTest` (Ktor `MockEngine`: refresh + retry, rejected refresh → session cleared).
- Demo account (dummyjson): `emilys` / `emilyspass`.

## Lab 7 — adaptive layouts with WindowSizeClass

- `ui/common/WindowLayout.kt`: `rememberPaneLayout()` reads `currentWindowAdaptiveInfoV2().windowSizeClass`
  (`material3-adaptive`) and returns `SINGLE` for compact width and `TWO` from the Material *medium*
  breakpoint (600 dp).
- **Onboarding**: compact — one column (pager, indicator, button); wide — swipeable illustration on the left,
  title / text (cross-fading with the page), indicator and buttons on the right.
- **Login**: compact — header above the form; wide — brand panel on the left, the form on the right.
- Try it: resize the desktop window, rotate the phone, or run on a tablet / foldable emulator.

## Lab 9 — local database with Room (KMP)

- **Dependencies**: `room3-runtime` 3.0.3, `sqlite-bundled` 2.7.1, `kotlinx-coroutines-core` in `commonMain`;
  plugins `com.google.devtools.ksp` and `androidx.room3`; `room3-compiler` for `kspAndroid`, `kspIosArm64`,
  `kspIosSimulatorArm64`, `kspJvm`; `room3 { schemaDirectory("$projectDir/schemas") }`.
- **Schema** is designed from the JSON of `GET /recipes` (dummyjson), see `data/remote/dto/RecipeDtos.kt`:

  | Table | Entity | Columns | Relation |
  |---|---|---|---|
  | `recipes` | `RecipeEntity` (Entity1) | `id` (API id, PK), `name`, `cuisine`, `difficulty`, `image`, `rating`, `saved_at` | — |
  | `recipe_details` | `RecipeDetailsEntity` (Entity2) | `id`, `recipe_id` (unique, FK → recipes, CASCADE), `prep_time_minutes`, `cook_time_minutes`, `servings`, `calories_per_serving`, `meal_types` | 1:1 |
  | `ingredients` | `IngredientEntity` (Entity3) | `id`, `recipe_id` (index, FK → recipes, CASCADE), `position`, `name` | 1:N |

  Left imperfect **on purpose** for the migrations of lab 10: `reviewCount` from the JSON is not stored,
  and `meal_types` keeps a list in one text column (`"Snack, Dessert"`).
- **DAOs** (`suspend` / `Flow`): `RecipeDao` (insert, delete, deleteById, observeAll, observeSavedIds,
  atomic `insertWithChildren`), `RecipeDetailsDao` and `IngredientDao` (insert, update, deleteById, observeAll).
- **Database**: `RecipesDatabase` (`@Database(version = 1)`, `@ConstructedBy`), `expect object
  RecipesDatabaseConstructor` (generated by Room), `getRoomDatabase(builder)` with `BundledSQLiteDriver()` and
  `Dispatchers.IO`. `getDatabaseBuilder()` in `androidMain`, `iosMain`, `jvmMain` decides where the file lives
  (Android: app `databases/`, iOS: `Documents/`, Desktop: `%APPDATA%\Smakolyk`, `~/Library/Application Support/Smakolyk`
  or `~/.local/share/Smakolyk`). One instance for the whole app — a Koin `single`.
- **Relations** (`@Transaction` queries): 1:1 `RecipeWithDetails` (`@Embedded` recipe + `@Relation` details?) →
  `observeRecipeWithDetails()`; 1:N `RecipeWithIngredients` (`@Embedded` recipe + `@Relation` list) →
  `observeRecipeWithIngredientsList()`.
- **Repositories and use cases**: `RecipesRepository` (network) and `SavedRecipesRepository` (Room);
  `GetRecipesUseCase`, `ObserveSavedRecipesUseCase`, `ObserveSavedRecipeIdsUseCase`, `ToggleSavedRecipeUseCase`,
  `RemoveSavedRecipeUseCase`.
- **Bottom navigation** with two pages on the home screen: *Recipes* — the result of the HTTP request,
  *Saved* — the result of the SQL query (recipe + details + ingredients).
- **Bookmark on every network item**: the first press saves the recipe to the database, the second press deletes it.
  The list is combined with the `Flow` of saved ids, so the icon (outlined / filled) is correct right after loading
  and also after a recipe is removed on the *Saved* tab.
- Tests (`./gradlew :shared:jvmTest`): `RecipeDaoTest` (relations, ignored duplicate, cascade delete,
  update / deleteById of Dao2 and Dao3), `ToggleSavedRecipeTest`.
- Checked on the Android emulator: saved recipes are still there after the app process is killed and restarted.

## Run

- Android: `./gradlew :androidApp:assembleDebug` (or Run in Android Studio)
- Desktop: `./gradlew :desktopApp:run`
- iOS: open `iosApp` in Xcode (macOS only)
