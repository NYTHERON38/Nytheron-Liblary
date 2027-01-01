package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.LibraryRepository
import com.example.data.model.AdminUserDetailData
import com.example.data.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUiState(
    val users: List<UserProfile> = emptyList(),
    val isLoadingUsers: Boolean = false,
    val usersError: String? = null,
    val searchQuery: String = "",
    val selectedUserProfile: UserProfile? = null,
    val selectedUserDetail: AdminUserDetailData? = null,
    val isLoadingDetail: Boolean = false,
    val detailError: String? = null,
)

class AdminViewModel(
    private val repository: LibraryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        loadUsers()
    }

    fun loadUsers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingUsers = true, usersError = null) }
            try {
                repository.fetchAllUsersForAdmin()
                    .onSuccess { list ->
                        _uiState.update { prev ->
                            prev.copy(
                                users = list,
                                isLoadingUsers = false,
                                usersError = null,
                            )
                        }
                    }
                    .onFailure { err ->
                        if (err is CancellationException) throw err
                        _uiState.update { prev ->
                            prev.copy(
                                isLoadingUsers = false,
                                usersError = err.localizedMessage
                                    ?: "Kullanıcı listesi yüklenemedi. Yetki veya bağlantıyı kontrol edin.",
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { prev ->
                    prev.copy(
                        isLoadingUsers = false,
                        usersError = e.localizedMessage ?: "Kullanıcı listesi yüklenemedi.",
                    )
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectUser(profile: UserProfile) {
        _uiState.update {
            it.copy(
                selectedUserProfile = profile,
                selectedUserDetail = null,
                isLoadingDetail = true,
                detailError = null,
            )
        }
        viewModelScope.launch {
            try {
                repository.fetchUserDetailForAdmin(profile)
                    .onSuccess { detail ->
                        _uiState.update { prev ->
                            if (prev.selectedUserProfile?.userId != profile.userId &&
                                prev.selectedUserProfile?.id != profile.id
                            ) {
                                return@update prev
                            }
                            prev.copy(
                                selectedUserDetail = detail,
                                isLoadingDetail = false,
                                detailError = null,
                            )
                        }
                    }
                    .onFailure { err ->
                        if (err is CancellationException) throw err
                        _uiState.update { prev ->
                            prev.copy(
                                isLoadingDetail = false,
                                detailError = err.localizedMessage
                                    ?: "Kullanıcı kitaplığı yüklenemedi.",
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { prev ->
                    prev.copy(
                        isLoadingDetail = false,
                        detailError = e.localizedMessage ?: "Kullanıcı kitaplığı yüklenemedi.",
                    )
                }
            }
        }
    }

    fun clearSelectedUser() {
        _uiState.update {
            it.copy(
                selectedUserProfile = null,
                selectedUserDetail = null,
                isLoadingDetail = false,
                detailError = null,
            )
        }
    }

    fun refreshSelectedUser() {
        val current = _uiState.value.selectedUserProfile ?: return
        selectUser(current)
    }
}
