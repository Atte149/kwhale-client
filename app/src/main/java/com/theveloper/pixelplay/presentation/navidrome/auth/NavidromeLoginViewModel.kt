package com.theveloper.pixelplay.presentation.navidrome.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import com.theveloper.pixelplay.data.navidrome.NavidromeRepository
import com.theveloper.pixelplay.data.worker.NavidromeSyncWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

sealed interface NavidromeLoginState {
    data object Idle : NavidromeLoginState
    data object Loading : NavidromeLoginState
    data class Success(val username: String) : NavidromeLoginState
    data class Error(val message: String) : NavidromeLoginState
}

@HiltViewModel
class NavidromeLoginViewModel @Inject constructor(
    private val repository: NavidromeRepository,
    private val workManager: WorkManager
) : ViewModel() {

    private val _state = MutableStateFlow<NavidromeLoginState>(NavidromeLoginState.Idle)
    val state: StateFlow<NavidromeLoginState> = _state.asStateFlow()

    fun login(serverUrl: String, username: String, password: String) {
        if (_state.value is NavidromeLoginState.Loading) return

        viewModelScope.launch {
            _state.value = NavidromeLoginState.Loading

            val result = repository.login(serverUrl, username, password)

            _state.value = result.fold(
                onSuccess = { username ->
                    // Auto-sync library from Navidrome
                    workManager.enqueueUniqueWork(
                        "navidrome_sync_all",
                        ExistingWorkPolicy.REPLACE,
                        NavidromeSyncWorker.startAllSync()
                    )
                    Timber.d("Navidrome library sync started after login")
                    NavidromeLoginState.Success(username)
                },
                onFailure = { NavidromeLoginState.Error(it.message ?: "Login failed") }
            )
        }
    }

    fun clearError() {
        if (_state.value is NavidromeLoginState.Error) {
            _state.value = NavidromeLoginState.Idle
        }
    }

    fun reset() {
        _state.value = NavidromeLoginState.Idle
    }
}
