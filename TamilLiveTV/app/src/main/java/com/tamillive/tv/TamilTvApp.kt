package com.tamillive.tv

import android.app.Application
import com.tamillive.tv.data.local.AppDatabase
import com.tamillive.tv.data.repo.ChannelRepository
import com.tamillive.tv.data.repo.LinkChecker
import com.tamillive.tv.data.repo.SettingsRepository
import com.tamillive.tv.player.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Tiny manual dependency container (no DI framework needed). */
class AppContainer(app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
    val db = AppDatabase.create(app)
    val settings = SettingsRepository(app)
    val repository = ChannelRepository(db.channelDao(), db.playlistDao(), http)
    val linkChecker = LinkChecker(http)
    val player = PlayerController(app, scope, repository, settings)
}

class TamilTvApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
