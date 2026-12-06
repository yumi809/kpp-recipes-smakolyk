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
 * Lab 10, version 2: `review_count` added — a new NOT NULL column, so it needs a default value
 * for the rows that already exist (automatic migration 1 -> 2).
 * Lab 10, version 3: column `image` renamed to `image_url` (automatic migration 2 -> 3 with a spec).
 */
@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val cuisine: String,
    val difficulty: String,
    @ColumnInfo(name = "image_url") val imageUrl: String,
    val rating: Double,
    @ColumnInfo(name = "saved_at") val savedAt: Long,
    @ColumnInfo(name = "review_count", defaultValue = "0") val reviewCount: Int = 0,
)
