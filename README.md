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

## Lab 10 — Room migrations (one change = one version)

Every step is a separate commit with its exported schema (`shared/schemas/.../1.json`–`4.json`).
After each step the app was installed over the previous build on the Android emulator **without deleting the
database** — the recipes saved in version 1 stayed visible.

| Version | Change | Migration | Commit |
|---|---|---|---|
| 1 → 2 | new NOT NULL column `recipes.review_count`, `@ColumnInfo(defaultValue = "0")` | automatic, `AutoMigration(from = 1, to = 2)` → `ALTER TABLE recipes ADD COLUMN review_count INTEGER NOT NULL DEFAULT 0` | `[Lab 10] DB version 2` |
| 2 → 3 | rename `recipes.image` → `image_url` | automatic with `@RenameColumn class Migration2To3 : AutoMigrationSpec` | `[Lab 10] DB version 3` |
| 3 → 4 | `recipe_details.meal_types` (`"Snack, Dessert"`) moved to the new table `recipe_meal_types` (one row per meal type, 1:N), `recipe_details` recreated without that column | **manual** `MIGRATION_3_4`, registered with `builder.addMigrations(MIGRATION_3_4)` | `[Lab 10] DB version 4` |

- **2 → 3, build without the spec first** — Room cannot tell a rename from "drop + add" and stops the build:
  `AutoMigration Failure: Please declare an interface extending 'AutoMigrationSpec', and annotate with the
  @RenameColumn or @DeleteColumn annotation to specify the change to be performed`. With the spec Room recreates
  `recipes` and copies `image` into `image_url`.
- **`MIGRATION_3_4`** (`data/local/db/Migrations.kt`): `CREATE TABLE recipe_meal_types` (SQL from `4.json`) →
  `INSERT … SELECT` with a recursive CTE that splits the text by commas and trims spaces →
  `CREATE TABLE _new_recipe_details` (SQL from `4.json`) → `INSERT … SELECT` that copies the ids →
  `DROP TABLE recipe_details` → `ALTER TABLE … RENAME` → `CREATE UNIQUE INDEX index_recipe_details_recipe_id`.
- **Tests** (`shared/src/jvmTest/.../MigrationTest.kt`, `MigrationTestHelper` + exported schemas):
  - `migrate1To2_oldRowsGetDefaultReviewCount` — old rows get `review_count = 0`;
  - `migrate2To3_keepsDataInRenamedColumn` — the value is in `image_url`, children of the recreated table survive;
  - `migrate3To4_splitsMealTypesIntoTable_keepsIdsAndLinks` — `"Dinner, Lunch"` → two rows, empty list → no rows,
    ids of `recipe_details` unchanged, links to `recipes` kept, `PRAGMA foreign_key_check` is clean;
  - `migrateAll_from1To4` — end-to-end: a version 1 database with data goes through all migrations;
  - `appConfiguration_opensVersion1Database` — opens a version 1 file with `getRoomDatabase()` (as the app does)
    and reads the recipe with details, ingredients and meal types through the DAO.
- On the emulator the database file of version 1 was checked after the last step: `PRAGMA user_version = 4`,
  `recipe_details` ids unchanged, meal types split into `recipe_meal_types`.

| Network page (lab 9) | Database page (lab 9) | Version 4 with data from version 1 |
|---|---|---|
| ![](docs/screenshots/lab9-recipes-network.png) | ![](docs/screenshots/lab9-saved-database.png) | ![](docs/screenshots/lab10-v4-saved-after-migrations.png) |

## Lab 11 — unit tests and instrumented tests

Unit tests live in `shared/src/commonTest` (they run on every target: JVM, Android, iOS), instrumented tests in
`shared/src/androidDeviceTest` (they run on an Android device / emulator). Configuration: `withDeviceTestBuilder`
with `AndroidJUnitRunner` in `shared/build.gradle.kts`, dependencies `androidx.test:runner`, `androidx.test.ext:junit`,
`room3-testing`. Fakes for repositories are in `commonTest/.../testing/Fakes.kt`.

**1. Mappers (unit)**

| Test class | What is checked |
|---|---|
| `data/recipes/RecipeMappersTest` (9) | `RecipeDto.toDomain()` (all fields, default values), `Recipe.toEntity(savedAt)`, `toDetailsEntity()` (1:1 row), `toIngredientEntities()` (order in `position`), `toMealTypeEntities()` (no duplicates), `SavedRecipeRelation.toDomain()` (sorting, missing details → zeros), round trip domain → Room rows → domain |
| `data/auth/AuthMappersTest` (3) | `LoginResponseDto.toDomain()` drops the tokens, `UserDto.toDomain()` (`image` → `avatarUrl`), `DataError.toLoginFailure()` for every error |

The auth mappers were private inside `RemoteAuthRepository`; they were moved to `data/auth/AuthMappers.kt` (internal)
so they can be tested.

**2. ViewModels (unit)** — `Dispatchers.setMain(UnconfinedTestDispatcher())` (`testing/MainDispatcherTest`),
`StateFlow` with `WhileSubscribed` is collected in `backgroundScope`, one-off effects are read from the `Channel`.

| Test class | Scenarios |
|---|---|
| `RecipesViewModelTest` (6) | loading until the response, saved recipes are marked, error → Retry, toggle saves + `Saved` effect, second toggle removes + `Removed` effect, removal on the "Saved" tab updates the bookmark |
| `SavedRecipesViewModelTest` (4) | initial loading state, list from the database, `Remove` intent, recipe saved on the first tab appears |
| `LoginViewModelTest` (8) | no errors while typing, empty form → errors + focus on username, short password → focus on password, live re-validation, success → `NavigateToHome` (username trimmed), wrong password / no internet → snackbar error, password visibility |
| `OnboardingViewModelTest` (5) | first page, "Next" scrolls, page settled, "Next" on the last page and "Skip" save the flag and open login |
| `HomeViewModelTest` (3) | loads the user, error → Retry, sign out |
| `AppViewModelTest` (3) | start screen: onboarding / login / home |

**3. Instrumented tests of the database (Android emulator)**

| Test class | What is checked on the device |
|---|---|
| `RecipeDaoInstrumentedTest` (5) | in-memory database from the Android `Context`: 1:1 and 1:N relations, duplicate insert ignored, `CASCADE` delete of all child tables, `Flow` emits after every change, update/delete in the child DAOs |
| `SavedRecipesRepositoryInstrumentedTest` (3) | database **file** opened like in the app (`getRoomDatabase`): recipe saved through the repository is read back unchanged, data survives closing and reopening the database, bookmark toggle saves and deletes |
| `MigrationInstrumentedTest` (2) | `MigrationTestHelper(instrumentation, …)`: a version 1 file migrates to version 4 without data loss; the app configuration opens a version 1 file (the Room Gradle plugin packs `shared/schemas` into the test APK) |

Results: `./gradlew :shared:jvmTest` — 58 tests, 0 failures; `./gradlew :shared:connectedAndroidDeviceTest`
on the emulator (Medium Phone, API 37) — 57 tests (47 common + 10 instrumented), 0 failures.

| Report on the emulator | Instrumented database tests |
|---|---|
| ![](docs/screenshots/lab11-device-tests-summary.png) | ![](docs/screenshots/lab11-device-tests-database.png) |

## Run

- Android: `./gradlew :androidApp:assembleDebug` (or Run in Android Studio)
- Desktop: `./gradlew :desktopApp:run`
- Unit tests (mappers, ViewModels, DAO, migrations): `./gradlew :shared:jvmTest`
- Instrumented tests (emulator or device connected): `./gradlew :shared:connectedAndroidDeviceTest`
- iOS: open `iosApp` in Xcode (macOS only)
