// language: Kotlin, file: RomioApp.kt, target: Android Application + DI container
package com.romio.remotecontrol

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.romio.remotecontrol.data.SettingsStore
import com.romio.remotecontrol.data.local.AppDatabase
import com.romio.remotecontrol.data.remote.GithubRepository
import com.romio.remotecontrol.data.repo.ConfigRepository
import com.romio.remotecontrol.security.ShaikhCheck
import com.romio.remotecontrol.security.TokenVault
import com.romio.remotecontrol.vm.DashboardViewModel
import com.romio.remotecontrol.vm.DialogEditViewModel
import com.romio.remotecontrol.vm.DialogViewModel
import com.romio.remotecontrol.vm.FeatureViewModel
import com.romio.remotecontrol.vm.GithubViewModel
import com.romio.remotecontrol.vm.JsonEditorViewModel
import com.romio.remotecontrol.vm.ProjectViewModel
import com.romio.remotecontrol.vm.SettingsViewModel
import com.romio.remotecontrol.vm.UrlViewModel

class RomioApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Native package-name guard. A renamed / repackaged build dies here.
        ShaikhCheck.verify(this)
        container = AppContainer(this)
    }
}

/** Manual DI — one graph, no framework, no reflection surprises. */
class AppContainer(context: Context) {
    val db: AppDatabase = AppDatabase.get(context)
    val settings: SettingsStore = SettingsStore(context)
    val vault: TokenVault = TokenVault(context)
    val github: GithubRepository
    val config: ConfigRepository = ConfigRepository(db)

    init {
        val (api, http) = GithubRepository.create(vault)
        github = GithubRepository(api, settings, vault, http)
    }
}

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val vm: ViewModel = when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
                DashboardViewModel(container)
            modelClass.isAssignableFrom(DialogViewModel::class.java) ->
                DialogViewModel(container)
            modelClass.isAssignableFrom(DialogEditViewModel::class.java) ->
                DialogEditViewModel(container)
            modelClass.isAssignableFrom(FeatureViewModel::class.java) ->
                FeatureViewModel(container)
            modelClass.isAssignableFrom(JsonEditorViewModel::class.java) ->
                JsonEditorViewModel(container)
            modelClass.isAssignableFrom(ProjectViewModel::class.java) ->
                ProjectViewModel(container)
            modelClass.isAssignableFrom(UrlViewModel::class.java) ->
                UrlViewModel(container)
            modelClass.isAssignableFrom(GithubViewModel::class.java) ->
                GithubViewModel(container)
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(container)
            else -> error("Unknown ViewModel: ${modelClass.name}")
        }
        return vm as T
    }
}
