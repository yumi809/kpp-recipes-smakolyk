package ua.chnu.kpp.recipes.data.local.db.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import ua.chnu.kpp.recipes.data.local.db.entity.IngredientEntity

/** Dao3 — ingredients. */
@Dao
interface IngredientDao {

    @Insert
    suspend fun insert(ingredient: IngredientEntity): Long

    @Update
    suspend fun update(ingredient: IngredientEntity): Int

    @Query("DELETE FROM ingredients WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT * FROM ingredients ORDER BY recipe_id, position")
    fun observeAll(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM ingredients WHERE recipe_id = :recipeId ORDER BY position")
    fun observeByRecipe(recipeId: Long): Flow<List<IngredientEntity>>
}
