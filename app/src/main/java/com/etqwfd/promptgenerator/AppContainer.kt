package com.etqwfd.promptgenerator

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.etqwfd.promptgenerator.core.UpdateChecker
import com.etqwfd.promptgenerator.data.HistoryRepository
import com.etqwfd.promptgenerator.data.SettingsRepository
import com.etqwfd.promptgenerator.data.TemplateRepository
import com.etqwfd.promptgenerator.network.ArkClient
import com.etqwfd.promptgenerator.network.ExternalImageClient
import com.etqwfd.promptgenerator.network.NightmareClient
import com.etqwfd.promptgenerator.network.OfficialQuotaClient
import com.etqwfd.promptgenerator.network.QuotaClient
import com.etqwfd.promptgenerator.viewmodel.ExternalImageViewModel
import com.etqwfd.promptgenerator.viewmodel.GenerateViewModel
import com.etqwfd.promptgenerator.viewmodel.HistoryViewModel
import com.etqwfd.promptgenerator.viewmodel.ImageAppViewModel
import com.etqwfd.promptgenerator.viewmodel.NightmareViewModel
import com.etqwfd.promptgenerator.viewmodel.ImageViewModel
import com.etqwfd.promptgenerator.viewmodel.OptimizeViewModel
import com.etqwfd.promptgenerator.viewmodel.ReasoningViewModel
import com.etqwfd.promptgenerator.viewmodel.SettingsViewModel
import com.etqwfd.promptgenerator.viewmodel.TemplatesViewModel
import com.etqwfd.promptgenerator.viewmodel.TranslateViewModel

class AppContainer(context: Context) {
    val appContext = context.applicationContext
    val settings = SettingsRepository(appContext)
    val history = HistoryRepository(appContext)
    val templates = TemplateRepository(appContext)
    val ark = ArkClient()
    val externalImages = ExternalImageClient()
    val quota = QuotaClient()
    val officialQuota = OfficialQuotaClient()
    val nightmare = NightmareClient()
    val updates = UpdateChecker(appContext, settings)
}

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(GenerateViewModel::class.java) ->
                GenerateViewModel(container.settings, container.ark, container.history) as T

            modelClass.isAssignableFrom(OptimizeViewModel::class.java) ->
                OptimizeViewModel(container.settings, container.ark, container.history) as T

            modelClass.isAssignableFrom(ImageViewModel::class.java) ->
                ImageViewModel(container.appContext, container.settings, container.ark, container.history) as T

            modelClass.isAssignableFrom(TranslateViewModel::class.java) ->
                TranslateViewModel(container.settings, container.ark, container.history) as T

            modelClass.isAssignableFrom(ReasoningViewModel::class.java) ->
                ReasoningViewModel(container.settings, container.ark, container.history) as T

            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(
                    container.settings,
                    container.ark,
                    container.history,
                    container.updates
                ) as T

            modelClass.isAssignableFrom(HistoryViewModel::class.java) ->
                HistoryViewModel(container.history) as T

            modelClass.isAssignableFrom(TemplatesViewModel::class.java) ->
                TemplatesViewModel(container.templates) as T

            modelClass.isAssignableFrom(ImageAppViewModel::class.java) ->
                ImageAppViewModel(
                    container.appContext as android.app.Application,
                    container.settings,
                    container.quota,
                    container.officialQuota
                ) as T

            modelClass.isAssignableFrom(NightmareViewModel::class.java) ->
                NightmareViewModel(
                    container.appContext as android.app.Application,
                    container.settings,
                    container.nightmare
                ) as T

            modelClass.isAssignableFrom(ExternalImageViewModel::class.java) ->
                ExternalImageViewModel(container.settings, container.externalImages, container.history) as T

            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
