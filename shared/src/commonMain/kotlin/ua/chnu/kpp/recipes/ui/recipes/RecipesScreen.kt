package ua.chnu.kpp.recipes.ui.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ua.chnu.kpp.recipes.resources.Res
import ua.chnu.kpp.recipes.resources.home_retry
import ua.chnu.kpp.recipes.resources.ic_bookmark
import ua.chnu.kpp.recipes.resources.ic_bookmark_border
import ua.chnu.kpp.recipes.resources.recipe_meta
import ua.chnu.kpp.recipes.resources.recipe_save
import ua.chnu.kpp.recipes.resources.recipe_stats
import ua.chnu.kpp.recipes.resources.recipe_unsave
import ua.chnu.kpp.recipes.resources.recipes_load_error
import ua.chnu.kpp.recipes.resources.snack_removed
import ua.chnu.kpp.recipes.resources.snack_saved
import ua.chnu.kpp.recipes.ui.common.CollectEffects
import kotlin.math.roundToInt

@Composable
fun RecipesRoute(
    onMessage: suspend (String) -> Unit,
    viewModel: RecipesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is RecipesEffect.Saved -> onMessage(getString(Res.string.snack_saved, effect.name))
            is RecipesEffect.Removed -> onMessage(getString(Res.string.snack_removed, effect.name))
        }
    }
    RecipesScreen(state = state, onIntent = viewModel::onIntent)
}

@Composable
internal fun RecipesScreen(state: RecipesState, onIntent: (RecipesIntent) -> Unit) {
    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        state.hasError -> Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(Res.string.recipes_load_error), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { onIntent(RecipesIntent.Retry) }) { Text(stringResource(Res.string.home_retry)) }
        }

        else -> LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.items, key = { it.recipe.id }) { item ->
                RecipeCard(item = item, onToggle = { onIntent(RecipesIntent.ToggleSaved(item.recipe)) })
            }
        }
    }
}

@Composable
private fun RecipeCard(item: RecipeItem, onToggle: () -> Unit) {
    val recipe = item.recipe
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(recipe.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(Res.string.recipe_meta, recipe.cuisine, recipe.difficulty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(Res.string.recipe_stats, recipe.rating.oneDecimal(), recipe.totalTimeMinutes, recipe.caloriesPerServing, recipe.reviewCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Outlined icon = not in the database, filled icon = saved
            IconToggleButton(checked = item.isSaved, onCheckedChange = { onToggle() }) {
                Icon(
                    painter = painterResource(if (item.isSaved) Res.drawable.ic_bookmark else Res.drawable.ic_bookmark_border),
                    contentDescription = stringResource(if (item.isSaved) Res.string.recipe_unsave else Res.string.recipe_save),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

internal fun Double.oneDecimal(): String = ((this * 10).roundToInt() / 10.0).toString()
