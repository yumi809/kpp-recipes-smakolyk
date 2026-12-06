package ua.chnu.kpp.recipes.data.local.db.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow
import ua.chnu.kpp.recipes.data.local.db.entity.IngredientEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeDetailsEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeEntity
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeMealTypeEntity
import ua.chnu.kpp.recipes.data.local.db.relation.RecipeWithDetails
import ua.chnu.kpp.recipes.data.local.db.relation.RecipeWithIngredients
import ua.chnu.kpp.recipes.data.local.db.relation.SavedRecipeRelation

/** Dao1 — recipes and the queries over their relations. */
@Dao
interface RecipeDao {

    /** IGNORE (not REPLACE): REPLACE would delete the old row and cascade-delete its children. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(recipe: RecipeEntity): Long

    @Insert
    suspend fun insertDetails(details: RecipeDetailsEntity): Long

    @Insert
    suspend fun insertIngredients(ingredients: List<IngredientEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMealTypes(mealTypes: List<RecipeMealTypeEntity>)

    /** Saves a recipe with all its children atomically; does nothing if it is already saved. */
    @Transaction
    suspend fun insertWithChildren(
        recipe: RecipeEntity,
        details: RecipeDetailsEntity,
        ingredients: List<IngredientEntity>,
        mealTypes: List<RecipeMealTypeEntity> = emptyList(),
    ): Boolean {
        if (insert(recipe) == -1L) return false
        insertDetails(details.copy(recipeId = recipe.id))
        insertIngredients(ingredients.map { it.copy(recipeId = recipe.id) })
        insertMealTypes(mealTypes.map { it.copy(recipeId = recipe.id) })
        return true
    }

    @Delete
    suspend fun delete(recipe: RecipeEntity): Int

    /** Details and ingredients are removed by `ON DELETE CASCADE`. */
    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT EXISTS(SELECT 1 FROM recipes WHERE id = :id)")
    suspend fun exists(id: Long): Boolean

    @Query("SELECT * FROM recipes ORDER BY saved_at DESC")
    fun observeAll(): Flow<List<RecipeEntity>>

    /** Ids only — used to draw the bookmark state of every item in the network list. */
    @Query("SELECT id FROM recipes")
    fun observeSavedIds(): Flow<List<Long>>

    /** 1:1 for one recipe. */
    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id")
    fun observeRecipeWithDetails(id: Long): Flow<RecipeWithDetails?>

    /** 1:1 for all recipes. */
    @Transaction
    @Query("SELECT * FROM recipes ORDER BY saved_at DESC")
    fun observeRecipesWithDetails(): Flow<List<RecipeWithDetails>>

    /** 1:N — every recipe with its list of ingredients. */
    @Transaction
    @Query("SELECT * FROM recipes ORDER BY saved_at DESC")
    fun observeRecipeWithIngredientsList(): Flow<List<RecipeWithIngredients>>

    @Transaction
    @Query("SELECT * FROM recipes ORDER BY saved_at DESC")
    fun observeSavedRecipes(): Flow<List<SavedRecipeRelation>>
}
