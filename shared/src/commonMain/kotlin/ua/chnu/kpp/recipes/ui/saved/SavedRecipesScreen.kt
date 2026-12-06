package ua.chnu.kpp.recipes.ui.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ua.chnu.kpp.recipes.domain.recipes.Recipe
import ua.chnu.kpp.recipes.resources.Res
import ua.chnu.kpp.recipes.resources.ic_bookmark
import ua.chnu.kpp.recipes.resources.recipe_meta
import ua.chnu.kpp.recipes.resources.recipe_stats
import ua.chnu.kpp.recipes.resources.recipe_unsave
import ua.chnu.kpp.recipes.resources.saved_count
import ua.chnu.kpp.recipes.resources.saved_empty_text
import ua.chnu.kpp.recipes.resources.saved_empty_title
import ua.chnu.kpp.recipes.resources.saved_ingredients
import ua.chnu.kpp.recipes.resources.saved_meal_types
import ua.chnu.kpp.recipes.resources.saved_servings
import ua.chnu.kpp.recipes.ui.recipes.oneDecimal

@Composable
fun SavedRecipesRoute(viewModel: SavedRecipesViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SavedRecipesScreen(state = state, onIntent = viewModel::onIntent)
}

@Composable
internal fun SavedRecipesScreen(state: SavedState, onIntent: (SavedIntent) -> Unit) {
    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        state.recipes.isEmpty() -> Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(Res.string.saved_empty_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.saved_empty_text),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }

        else -> LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    stringResource(Res.string.saved_count, state.recipes.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(state.recipes, key = { it.id }) { recipe ->
                SavedRecipeCard(recipe = recipe, onRemove = { onIntent(SavedIntent.Remove(recipe.id)) })
            }
        }
    }
}

@Composable
private fun SavedRecipeCard(recipe: Recipe, onRemove: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(recipe.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(Res.string.recipe_meta, recipe.cuisine, recipe.difficulty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(Res.string.recipe_stats, recipe.rating.oneDecimal(), recipe.totalTimeMinutes, recipe.caloriesPerServing, recipe.reviewCount),
                    style = MaterialTheme.typography.bodySmall,
                )
                // 1:1 relation (recipe_details)
                Text(
                    stringResource(Res.string.saved_servings, recipe.servings, recipe.prepTimeMinutes, recipe.cookTimeMinutes),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (recipe.mealTypes.isNotEmpty()) {
                    Text(
                        stringResource(Res.string.saved_meal_types, recipe.mealTypes.joinToString(", ")),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                // 1:N relation (ingredients)
                Text(
                    stringResource(Res.string.saved_ingredients, recipe.ingredients.size, recipe.ingredients.joinToString(", ")),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    painter = painterResource(Res.drawable.ic_bookmark),
                    contentDescription = stringResource(Res.string.recipe_unsave),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
