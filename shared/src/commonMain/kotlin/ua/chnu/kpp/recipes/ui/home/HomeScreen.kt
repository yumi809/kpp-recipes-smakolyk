package ua.chnu.kpp.recipes.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ua.chnu.kpp.recipes.resources.Res
import ua.chnu.kpp.recipes.resources.app_title
import ua.chnu.kpp.recipes.resources.home_greeting
import ua.chnu.kpp.recipes.resources.home_sign_out
import ua.chnu.kpp.recipes.resources.ic_bookmark
import ua.chnu.kpp.recipes.resources.ic_logout
import ua.chnu.kpp.recipes.resources.ic_menu_book
import ua.chnu.kpp.recipes.resources.tab_recipes
import ua.chnu.kpp.recipes.resources.tab_saved
import ua.chnu.kpp.recipes.ui.common.CollectEffects
import ua.chnu.kpp.recipes.ui.recipes.RecipesRoute
import ua.chnu.kpp.recipes.ui.saved.SavedRecipesRoute

/** Bottom navigation with two pages: the HTTP result and the SQL result. */
enum class HomeTab(val title: StringResource, val icon: DrawableResource) {
    RECIPES(Res.string.tab_recipes, Res.drawable.ic_menu_book),
    SAVED(Res.string.tab_saved, Res.drawable.ic_bookmark),
}

@Composable
fun HomeRoute(
    onSignedOut: () -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            HomeEffect.SignedOut -> onSignedOut()
        }
    }
    HomeScreen(state = state, onIntent = viewModel::onIntent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(state: HomeState, onIntent: (HomeIntent) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.RECIPES) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(Res.string.app_title), style = MaterialTheme.typography.titleLarge)
                        val name = state.user?.firstName?.ifBlank { null } ?: state.user?.username
                        if (name != null) {
                            Text(
                                stringResource(Res.string.home_greeting, name),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { onIntent(HomeIntent.SignOut) }) {
                        Icon(painterResource(Res.drawable.ic_logout), contentDescription = stringResource(Res.string.home_sign_out))
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                HomeTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(painterResource(item.icon), contentDescription = null) },
                        label = { Text(stringResource(item.title)) },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                HomeTab.RECIPES -> RecipesRoute(onMessage = { message ->
                    // a new message replaces the current one instead of waiting in a queue
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(message)
                    }
                })
                HomeTab.SAVED -> SavedRecipesRoute()
            }
        }
    }
}
