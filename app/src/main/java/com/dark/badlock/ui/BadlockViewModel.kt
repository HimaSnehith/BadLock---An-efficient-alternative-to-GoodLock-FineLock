package com.dark.badlock.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dark.badlock.data.AppUpdateInfo
import com.dark.badlock.data.InstalledModule
import com.dark.badlock.data.ModuleRepository
import com.dark.badlock.data.ModuleState
import com.dark.badlock.logic.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ModuleFilter(val label: String) {
    ALL("All"),
    INSTALLED("Installed"),
    AVAILABLE("Available"),
}

class BadlockViewModel(
    private val repository: ModuleRepository,
    private val appContext: Context,
) : ViewModel() {

    private val _moduleState = MutableStateFlow<ModuleState>(ModuleState.Loading)
    val moduleState: StateFlow<ModuleState> = _moduleState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _moduleFilter = MutableStateFlow(ModuleFilter.ALL)
    val moduleFilter: StateFlow<ModuleFilter> = _moduleFilter.asStateFlow()

    val searchResults: StateFlow<List<InstalledModule>> = combine(_moduleState, _searchQuery) { state, query ->
        if (query.isBlank() || state !is ModuleState.Success) return@combine emptyList()
        val trimmed = query.trim()
        state.modules.values.flatten().filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.packageName.contains(trimmed, ignoreCase = true) ||
                it.description.contains(trimmed, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _appUpdateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val appUpdateInfo: StateFlow<AppUpdateInfo?> = _appUpdateInfo.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private var lastAppUpdateCheckMs: Long = 0L
    private var hasInitialized = false

    init {
        // Hydrate immediately from cache on a background thread so cold start never flashes empty unnecessarily.
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { repository.getCachedState() }
            if (cached != null && _moduleState.value is ModuleState.Loading) {
                _moduleState.value = cached
            }
            if (!hasInitialized) {
                hasInitialized = true
                refreshData(force = false)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateModuleFilter(filter: ModuleFilter) {
        _moduleFilter.value = filter
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun clearCacheAndRefresh() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.clearCache() }
            refreshData(force = true)
        }
    }

    fun refreshData(force: Boolean = false) {
        if (_isRefreshing.value && !force) return

        val hasData = _moduleState.value is ModuleState.Success
        if (!hasData) {
            _moduleState.value = ModuleState.Loading
        }
        _isRefreshing.value = true

        viewModelScope.launch {
            // Throttle GitHub API update checks to avoid hitting unauthenticated rate limits on every ON_RESUME.
            val now = System.currentTimeMillis()
            if (force || now - lastAppUpdateCheckMs > APP_UPDATE_THROTTLE_MS) {
                lastAppUpdateCheckMs = now
                launch { checkForSelfUpdate() }
            }

            try {
                _moduleState.value = repository.loadData(force)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    private suspend fun checkForSelfUpdate() {
        val update = UpdateChecker.checkAppUpdate() ?: return
        val currentVersion = try {
            appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName ?: "0.0"
        } catch (_: Exception) {
            "0.0"
        }

        if (UpdateChecker.isUpdateAvailable(currentVersion, update.latestVersion)) {
            _appUpdateInfo.value = update
            _showUpdateDialog.value = true
        }
    }

    class Factory(
        private val repository: ModuleRepository,
        private val appContext: Context,
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(BadlockViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return BadlockViewModel(repository, appContext.applicationContext) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }

    private companion object {
        const val APP_UPDATE_THROTTLE_MS = 6 * 60 * 60 * 1000L // 6 hours
    }
}
