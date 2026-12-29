package com.shadow.storyvault.di

import com.shadow.storyvault.data.local.WideCursorFactory
import android.content.Context
import androidx.room.Room
import com.shadow.storyvault.data.backup.ProjectBackup
import com.shadow.storyvault.data.export.LibraryExporter
import com.shadow.storyvault.data.export.ScriptExporter
import com.shadow.storyvault.data.image.ImageStore
import com.shadow.storyvault.data.local.ALL_MIGRATIONS
import com.shadow.storyvault.data.local.StoryVaultDatabase
import com.shadow.storyvault.data.prefs.UserPreferences
import com.shadow.storyvault.data.repository.IdeaRepository
import com.shadow.storyvault.data.repository.SaveQueue
import com.shadow.storyvault.data.repository.VaultRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: StoryVaultDatabase = Room.databaseBuilder(
        appContext,
        StoryVaultDatabase::class.java,
        "storyvault.db"
    ).addMigrations(*ALL_MIGRATIONS).openHelperFactory(WideCursorFactory()).build()

    val saves: SaveQueue = SaveQueue()
    val repository: VaultRepository = VaultRepository(database)
    val ideaRepository: IdeaRepository = IdeaRepository(database)
    val imageStore: ImageStore = ImageStore(appContext)
    val preferences: UserPreferences = UserPreferences(appContext)
    val backup: ProjectBackup = ProjectBackup(appContext, database, ideaRepository, imageStore, saves)
    val scriptExporter: ScriptExporter = ScriptExporter(appContext)
    val libraryExporter: LibraryExporter = LibraryExporter(appContext)
}
