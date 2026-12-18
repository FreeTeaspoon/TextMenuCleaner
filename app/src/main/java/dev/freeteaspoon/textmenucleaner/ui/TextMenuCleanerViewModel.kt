package dev.freeteaspoon.textmenucleaner.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.freeteaspoon.textmenucleaner.data.AppContainer
import dev.freeteaspoon.textmenucleaner.data.AppPreferences
import dev.freeteaspoon.textmenucleaner.data.MenuActionId
import dev.freeteaspoon.textmenucleaner.data.MenuSelection
import dev.freeteaspoon.textmenucleaner.data.ModuleApplyState
import dev.freeteaspoon.textmenucleaner.data.ModulePresence
import dev.freeteaspoon.textmenucleaner.data.ModuleRepository
import dev.freeteaspoon.textmenucleaner.data.ModuleStatus
import dev.freeteaspoon.textmenucleaner.data.PreferencesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class MenuUiState(
    val status: ModuleStatus = ModuleStatus(),
    val loaded: Boolean = false,
    val applying: Boolean = false,
    val refreshing: Boolean = true,
    val saveFailed: Boolean = false,
    val lastError: String = "",
)

sealed interface MenuMessage {
    data object Applied : MenuMessage
    data class Failed(val detail: String) : MenuMessage
    data object NeedRoot : MenuMessage
    data object NeedModule : MenuMessage
}

class TextMenuCleanerViewModel(
    private val preferencesFlow: Flow<AppPreferences>,
    private val moduleRepository: ModuleRepository,
    initialPreferences: AppPreferences,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val applyDebounceMillis: Long = APPLY_DEBOUNCE_MILLIS,
    autoRefresh: Boolean = true,
) : ViewModel() {
    constructor(
        preferencesRepository: PreferencesRepository,
        moduleRepository: ModuleRepository,
        initialPreferences: AppPreferences,
    ) : this(
        preferencesFlow = preferencesRepository.preferences,
        moduleRepository = moduleRepository,
        initialPreferences = initialPreferences,
    )

    val preferences: StateFlow<AppPreferences> = MutableStateFlow(initialPreferences).also { state ->
        viewModelScope.launch {
            preferencesFlow.collect { state.value = it }
        }
    }

    private val _menu = MutableStateFlow(MenuUiState())
    val menu: StateFlow<MenuUiState> = _menu.asStateFlow()

    private val _messages = MutableSharedFlow<MenuMessage>(extraBufferCapacity = 16)
    val messages: SharedFlow<MenuMessage> = _messages.asSharedFlow()

    private val applyMutex = Mutex()
    private var debounceJob: Job? = null
    @Volatile
    private var desiredSelection: MenuSelection? = null
    @Volatile
    private var dirty = false

    init {
        if (autoRefresh) {
            refresh(showRefreshingIndicator = false)
        }
    }

    fun refresh(showRefreshingIndicator: Boolean = true) {
        viewModelScope.launch {
            if (showRefreshingIndicator || !_menu.value.loaded) {
                _menu.value = _menu.value.copy(refreshing = true)
            }
            val status = withContext(ioDispatcher) { moduleRepository.readStatus() }
            val current = _menu.value
            // Preserve in-flight local toggles if the user is actively editing.
            val mergedStatus = if (dirty || current.applying) {
                status.copy(selection = desiredSelection ?: current.status.selection)
            } else {
                status
            }
            _menu.value = current.copy(
                status = mergedStatus,
                loaded = true,
                refreshing = false,
                saveFailed = if (!dirty && !current.applying) false else current.saveFailed,
            )
        }
    }

    fun setHidden(id: MenuActionId, hidden: Boolean) {
        val current = _menu.value
        if (!current.loaded) return
        when {
            !current.status.hasRoot -> {
                _messages.tryEmit(MenuMessage.NeedRoot)
                return
            }
            current.status.presence != ModulePresence.PRESENT -> {
                _messages.tryEmit(MenuMessage.NeedModule)
                return
            }
        }
        val next = current.status.selection.with(id, hidden)
        desiredSelection = next
        dirty = true
        _menu.value = current.copy(
            status = current.status.copy(selection = next),
            applying = true,
            saveFailed = false,
            lastError = "",
        )
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            if (applyDebounceMillis > 0L) {
                delay(applyDebounceMillis)
            }
            drainApplyQueue()
        }
    }

    private suspend fun drainApplyQueue() {
        if (!applyMutex.tryLock()) return
        try {
            var lastCode = 0
            var lastStderr = ""
            var lastStdout = ""
            while (dirty) {
                dirty = false
                val target = desiredSelection ?: break
                val result = withContext(ioDispatcher) { moduleRepository.apply(target) }
                lastCode = result.code
                lastStderr = result.stderr
                lastStdout = result.stdout
            }
            val refreshed = withContext(ioDispatcher) { moduleRepository.readStatus() }
            if (dirty) {
                // Another toggle landed while reading status; keep local selection and loop once more.
                _menu.value = _menu.value.copy(
                    status = refreshed.copy(selection = desiredSelection ?: refreshed.selection),
                )
            } else {
                val succeeded = lastCode == 0 && refreshed.applyState != ModuleApplyState.SKIPPED
                val detail = refreshed.detail.ifBlank {
                    lastStderr.ifBlank { lastStdout }.trim()
                }
                _menu.value = _menu.value.copy(
                    status = refreshed,
                    loaded = true,
                    applying = false,
                    saveFailed = !succeeded,
                    lastError = if (succeeded) "" else detail,
                )
                if (succeeded) {
                    _messages.tryEmit(MenuMessage.Applied)
                } else {
                    _messages.tryEmit(MenuMessage.Failed(detail))
                }
            }
        } finally {
            applyMutex.unlock()
            if (dirty) {
                viewModelScope.launch { drainApplyQueue() }
            }
        }
    }

    class Factory(
        private val container: AppContainer,
        private val initialPreferences: AppPreferences,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TextMenuCleanerViewModel(
                preferencesRepository = container.preferences,
                moduleRepository = container.module,
                initialPreferences = initialPreferences,
            ) as T
        }
    }

    companion object {
        const val APPLY_DEBOUNCE_MILLIS = 350L

        internal fun forTesting(
            moduleRepository: ModuleRepository,
            ioDispatcher: CoroutineDispatcher,
            applyDebounceMillis: Long = 0L,
            autoRefresh: Boolean = false,
        ): TextMenuCleanerViewModel = TextMenuCleanerViewModel(
            preferencesFlow = emptyFlow(),
            moduleRepository = moduleRepository,
            initialPreferences = AppPreferences(),
            ioDispatcher = ioDispatcher,
            applyDebounceMillis = applyDebounceMillis,
            autoRefresh = autoRefresh,
        )
    }
}
