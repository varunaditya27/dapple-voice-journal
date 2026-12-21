package com.varunaditya27.dapple

import android.app.Application
import android.content.Context
import com.varunaditya27.dapple.data.SettingsStore
import com.varunaditya27.dapple.data.audio.AudioStorage
import com.varunaditya27.dapple.data.local.DappleDatabase
import com.varunaditya27.dapple.data.repository.EntryRepositoryImpl
import com.varunaditya27.dapple.data.repository.SearchRepositoryImpl
import com.varunaditya27.dapple.domain.repository.EntryRepository
import com.varunaditya27.dapple.domain.repository.SearchRepository

/** Manual dependency wiring: one object owns every long-lived dependency. */
class AppContainer(context: Context) {
    val settings = SettingsStore(context)
    val storage = AudioStorage(context.filesDir)
    val database: DappleDatabase by lazy { DappleDatabase.build(context) }
    val entries: EntryRepository by lazy { EntryRepositoryImpl(database, storage) }
    val search: SearchRepository by lazy { SearchRepositoryImpl(database) }
}

class DappleApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
