package ua.chnu.kpp.recipes.data.local.db.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import ua.chnu.kpp.recipes.data.local.db.entity.RecipeDetailsEntity

/** Dao2 — cooking details. */
@Dao
interface RecipeDetailsDao {

    @Insert
    suspend fun insert(details: RecipeDetailsEntity): Long

    @Update
    suspend fun update(details: RecipeDetailsEntity): Int

    @Query("DELETE FROM recipe_details WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT * FROM recipe_details WHERE recipe_id = :recipeId")
    suspend fun getByRecipeId(recipeId: Long): RecipeDetailsEntity?

    @Query("SELECT * FROM recipe_details ORDER BY id")
    fun observeAll(): Flow<List<RecipeDetailsEntity>>
}
