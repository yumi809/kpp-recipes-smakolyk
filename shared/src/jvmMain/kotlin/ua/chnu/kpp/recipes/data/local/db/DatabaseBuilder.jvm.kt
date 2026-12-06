package ua.chnu.kpp.recipes.data.local.db

import androidx.room3.Room
import androidx.room3.RoomDatabase
import java.io.File

/** A persistent per-user location (java.io.tmpdir may be cleared on reboot). */
fun getDatabaseBuilder(): RoomDatabase.Builder<RecipesDatabase> =
    Room.databaseBuilder<RecipesDatabase>(name = databaseFile().absolutePath)

fun databaseFile(): File = File(appDataDir(), DATABASE_FILE_NAME)

private fun appDataDir(): File {
    val os = System.getProperty("os.name").lowercase()
    val home = System.getProperty("user.home")
    val dir = when {
        "win" in os -> File(System.getenv("APPDATA") ?: home, "Smakolyk")
        "mac" in os -> File(home, "Library/Application Support/Smakolyk")
        else -> File(home, ".local/share/Smakolyk")
    }
    return dir.apply { mkdirs() }
}
