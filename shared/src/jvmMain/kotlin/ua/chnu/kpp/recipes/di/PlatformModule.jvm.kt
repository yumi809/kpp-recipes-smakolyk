package ua.chnu.kpp.recipes.di

import eu.anifantakis.lib.ksafe.KSafe
import eu.anifantakis.lib.ksafe.KSafeConfig
import org.koin.dsl.module
import ua.chnu.kpp.recipes.data.local.db.getDatabaseBuilder
import java.io.File

actual val platformModule = module {
    single {
        KSafe(
            baseDir = File(System.getProperty("user.home"), ".smakolyk"),
            config = KSafeConfig(appNamespace = "ua.chnu.kpp.recipes"),
        )
    }
    // Lab 9: the only platform-specific part of the database is where the file lives
    single { getDatabaseBuilder() }
}
