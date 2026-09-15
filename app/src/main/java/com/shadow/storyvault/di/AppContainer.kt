package com.shadow.storyvault.di

import android.content.Context
import androidx.room.Room
import com.shadow.storyvault.data.export.LibraryExporter
import com.shadow.storyvault.data.export.ScriptExporter
import com.shadow.storyvault.data.image.ImageStore
import com.shadow.storyvault.data.local.MIGRATION_1_2
import com.shadow.storyvault.data.local.MIGRATION_2_3
import com.shadow.storyvault.data.local.MIGRATION_3_4
import com.shadow.storyvault.data.local.StoryVaultDatabase
import com.shadow.storyvault.data.prefs.UserPreferences
import com.shadow.storyvault.data.repository.IdeaRepository
import com.shadow.storyvault.data.repository.VaultRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: StoryVaultDatabase = Room.databaseBuilder(
        appContext,
        StoryVaultDatabase::class.java,
        "storyvault.db"
    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()

    val repository: VaultRepository = VaultRepository(database)
    val ideaRepository: IdeaRepository = IdeaRepository(database)
    val imageStore: ImageStore = ImageStore(appContext)
    val preferences: UserPreferences = UserPreferences(appContext)
    val scriptExporter: ScriptExporter = ScriptExporter(appContext)
    val libraryExporter: LibraryExporter = LibraryExporter(appContext)
}
