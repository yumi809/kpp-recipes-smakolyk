package ua.chnu.kpp.recipes.data.local.db

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase

/** App-private database directory (/data/data/<package>/databases). */
fun getDatabaseBuilder(context: Context): RoomDatabase.Builder<RecipesDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath(DATABASE_FILE_NAME)
    return Room.databaseBuilder<RecipesDatabase>(context = appContext, name = dbFile.absolutePath)
}
