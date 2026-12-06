package com.eujc.cantiques

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eujc.cantiques.core.audio.AudioPlaybackController
import com.eujc.cantiques.core.audio.AudioPlayerUiState
import com.eujc.cantiques.core.data.HymnRepository
import com.eujc.cantiques.core.data.I18nManager
import com.eujc.cantiques.core.data.OtaCheckResult
import com.eujc.cantiques.core.data.OtaInstallOutcome
import com.eujc.cantiques.core.data.OtaUpdateManager
import com.eujc.cantiques.core.data.UserStorageRepository
import com.eujc.cantiques.core.design.LocalCantiquesLocale
import com.eujc.cantiques.core.model.CanonicalCorpus
import com.eujc.cantiques.core.model.CatalogData
import com.eujc.cantiques.core.model.OtaReleaseManifest
import com.eujc.cantiques.core.model.SearchIndexData
import com.eujc.cantiques.core.model.StatsData
import com.eujc.cantiques.core.model.StoredHymnRef
import com.eujc.cantiques.core.model.UserPreferences
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OtaUiState(
    val checking: Boolean = false,
    val checkResult: OtaCheckResult? = null,
    val downloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val installError: String? = null,
    val pendingInstallIntent: Intent? = null,
    val pendingPermissionIntent: Intent? = null,
    val dismissedManifestVersion: Int? = null,
)

class CantiquesAppViewModel(application: Application) : AndroidViewModel(application) {
    val hymnRepo = HymnRepository(application)
    val storageRepo = UserStorageRepository(application)
    val i18n = I18nManager(application)
    val audioController = AudioPlaybackController(application, viewModelScope)
    val audioState: StateFlow<AudioPlayerUiState> = audioController.uiState
    private val otaManager = OtaUpdateManager(application)

    private val _catalog = MutableStateFlow<CatalogData?>(null)
    val catalog: StateFlow<CatalogData?> = _catalog.asStateFlow()

    private val _stats = MutableStateFlow<StatsData?>(null)
    val stats: StateFlow<StatsData?> = _stats.asStateFlow()

    private val _searchIndex = MutableStateFlow<SearchIndexData?>(null)
    val searchIndex: StateFlow<SearchIndexData?> = _searchIndex.asStateFlow()

    private val _otaState = MutableStateFlow(OtaUiState())
    val otaState: StateFlow<OtaUiState> = _otaState.asStateFlow()

    private val _preferredHymnLang = MutableStateFlow<String?>(null)
    val preferredHymnLang: StateFlow<String?> = _preferredHymnLang.asStateFlow()

    val preferences: StateFlow<UserPreferences> = storageRepo.preferencesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UserPreferences(),
    )

    val favorites: StateFlow<List<StoredHymnRef>> = storageRepo.favoritesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    val recents: StateFlow<List<StoredHymnRef>> = storageRepo.recentsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    init {
        viewModelScope.launch {
            coroutineScope {
                val catalogDeferred = async { runCatching { hymnRepo.loadCatalog() }.getOrNull() }
                val statsDeferred = async { runCatching { hymnRepo.loadStats() }.getOrNull() }
                val searchDeferred = async { runCatching { hymnRepo.loadSearchIndex() }.getOrNull() }
                catalogDeferred.await()?.let { _catalog.value = it }
                statsDeferred.await()?.let { _stats.value = it }
                searchDeferred.await()?.let { _searchIndex.value = it }
            }
            checkForUpdates(silent = true)
        }
    }

    fun effectiveLocale(): String = i18n.resolveEffectiveLocale(preferences.value.uiLanguage)

    @Composable
    fun tr(key: String, params: Map<String, Any?> = emptyMap()): String {
        val locale = LocalCantiquesLocale.current
        return i18n.t(key, locale, params)
    }

    fun t(key: String, params: Map<String, Any?> = emptyMap()): String {
        return i18n.t(key, effectiveLocale(), params)
    }

    fun setPreferredHymnLang(code: String?) {
        _preferredHymnLang.value = code
    }

    suspend fun loadCorpus(categoryId: String): CanonicalCorpus? = hymnRepo.loadCorpusByCategory(categoryId)

    fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        viewModelScope.launch {
            storageRepo.updatePreferences(transform)
        }
    }

    fun toggleFavorite(id: String, category: String) {
        viewModelScope.launch {
            storageRepo.toggleFavorite(id, category)
        }
    }

    fun clearFavorites() {
        viewModelScope.launch { storageRepo.clearFavorites() }
    }

    fun recordRecent(id: String, category: String) {
        viewModelScope.launch {
            storageRepo.recordRecent(id, category)
        }
    }

    fun clearRecents() {
        viewModelScope.launch { storageRepo.clearRecents() }
    }

    suspend fun exportBackupJson(): String = storageRepo.exportBackupJson()

    suspend fun importBackupJson(rawJson: String): Boolean {
        return storageRepo.importBackupJson(rawJson).isSuccess
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        if (_otaState.value.checking) return
        viewModelScope.launch {
            _otaState.value = _otaState.value.copy(
                checking = true,
                installError = if (silent) _otaState.value.installError else null,
            )
            val result = otaManager.checkForUpdate()
            _otaState.value = _otaState.value.copy(
                checking = false,
                checkResult = result,
            )
        }
    }

    fun downloadAndInstallUpdate(manifest: OtaReleaseManifest) {
        viewModelScope.launch {
            _otaState.value = _otaState.value.copy(
                downloading = true,
                downloadProgress = 0f,
                installError = null,
                pendingInstallIntent = null,
                pendingPermissionIntent = null,
            )
            when (val outcome = otaManager.downloadAndPrepareInstall(manifest) { p ->
                _otaState.value = _otaState.value.copy(downloadProgress = p)
            }) {
                is OtaInstallOutcome.ReadyToInstall -> {
                    _otaState.value = _otaState.value.copy(
                        downloading = false,
                        downloadProgress = 1f,
                        pendingInstallIntent = outcome.intent,
                    )
                }
                is OtaInstallOutcome.NeedsPermission -> {
                    _otaState.value = _otaState.value.copy(
                        downloading = false,
                        pendingPermissionIntent = outcome.settingsIntent,
                    )
                }
                is OtaInstallOutcome.Error -> {
                    _otaState.value = _otaState.value.copy(
                        downloading = false,
                        installError = outcome.message,
                    )
                }
            }
        }
    }

    fun consumePendingIntents() {
        _otaState.value = _otaState.value.copy(
            pendingInstallIntent = null,
            pendingPermissionIntent = null,
        )
    }

    fun dismissUpdateBanner(versionCode: Int) {
        _otaState.value = _otaState.value.copy(dismissedManifestVersion = versionCode)
    }

    fun openReportCustomTab(
        context: Context,
        scope: String = "global",
        categoryId: String? = null,
        hymnId: String? = null,
        versionId: String? = null,
    ) {
        val builder = Uri.parse("${BuildConfig.PWA_BASE_URL}/signaler").buildUpon()
            .appendQueryParameter("scope", scope)
            .appendQueryParameter("source", "android")
            .appendQueryParameter("appVersion", BuildConfig.VERSION_NAME)
        if (!categoryId.isNullOrBlank()) builder.appendQueryParameter("category", categoryId)
        if (!hymnId.isNullOrBlank()) builder.appendQueryParameter("hymn", hymnId)
        if (!versionId.isNullOrBlank()) builder.appendQueryParameter("version", versionId)

        val uri = builder.build()
        runCatching {
            val customTabs = CustomTabsIntent.Builder().setShowTitle(true).build()
            customTabs.launchUrl(context, uri)
        }.onFailure {
            val fallback = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(fallback)
        }
    }

    override fun onCleared() {
        audioController.release()
        super.onCleared()
    }
}
