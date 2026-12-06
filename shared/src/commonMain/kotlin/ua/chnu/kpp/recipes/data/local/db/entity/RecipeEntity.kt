package ua.chnu.kpp.recipes.data.local.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Entity1 — a saved recipe (table `recipes`).
 *
 * The primary key is the recipe id from the API, so the same recipe cannot be saved twice and the
 * network list can tell which recipes are already in the database.
 *
 * Designed with a gap on purpose (needed for the migrations in lab 10):
 * the API field `reviewCount` is not stored yet.
 */
@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val cuisine: String,
    val difficulty: String,
    val image: String,
    val rating: Double,
    @ColumnInfo(name = "saved_at") val savedAt: Long,
)
