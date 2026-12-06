package ua.chnu.kpp.recipes.di

import eu.anifantakis.lib.ksafe.KSafe
import org.koin.android.ext.koin.androidApplication
import org.koin.dsl.module
import ua.chnu.kpp.recipes.data.local.db.getDatabaseBuilder

actual val platformModule = module {
    single { KSafe(androidApplication()) }
    single { getDatabaseBuilder(androidApplication()) }
}
