package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.model.AccountChannel
import com.musx.player.data.model.YouTubeAccount
import com.musx.player.data.repository.AuthStore
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.YouTubeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages Google / YouTube account login session, profile information, channel switching, and sign out.
 */
class AccountViewModel(
    app: Application,
    private val authStore: AuthStore = AuthStore(app),
    private val preferencesRepository: PreferencesRepository = PreferencesRepository(app),
    private val youTubeRepository: YouTubeRepository = YouTubeRepository()
) : AndroidViewModel(app) {

    val activeAccount: StateFlow<YouTubeAccount?> = preferencesRepository.activeAccount
    val allAccounts: StateFlow<List<YouTubeAccount>> = authStore.accounts

    private val _channels = MutableStateFlow<List<AccountChannel>>(emptyList())
    val channels: StateFlow<List<AccountChannel>> = _channels.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var refreshJob: Job? = null

    fun refreshProfile() {
        val account = preferencesRepository.activeAccount.value
        if (account == null) {
            refreshJob?.cancel()
            _channels.value = emptyList()
            _isLoading.value = false
            return
        }
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _isLoading.value = true
            try {
                val profile = youTubeRepository.fetchAccountProfile()
                if (profile != null) {
                    preferencesRepository.updateAccountProfile(
                        name = profile.name,
                        email = profile.email,
                        avatarUrl = profile.avatarUrl
                    )
                }
                _channels.value = youTubeRepository.accountChannels()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun switchAccount(account: YouTubeAccount) {
        viewModelScope.launch {
            authStore.saveYouTubeAccount(account)
            preferencesRepository.setYouTubeAccount(account)
            youTubeRepository.onAccountChanged()
            refreshProfile()
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authStore.clear()
            preferencesRepository.setYouTubeAccount(null)
            youTubeRepository.onAccountChanged()
            _channels.value = emptyList()
        }
    }
}
