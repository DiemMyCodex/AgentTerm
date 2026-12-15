package com.termux.state

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class VaultCoordinator(
    private val repo: VaultRepository,
    private val scope: CoroutineScope,
    private val updateVault: ((VaultScreenState) -> VaultScreenState) -> Unit
) {

    fun load() {
        updateVault { it.copy(isLoading = true, loadError = null) }
        scope.launch {
            repo.loadProfiles()
                .onSuccess { list -> updateVault { it.copy(isLoading = false, profiles = list) } }
                .onFailure { err ->
                    updateVault { it.copy(isLoading = false, loadError = err.message ?: "Load failed") }
                }
        }
    }

    fun save(id: String?, name: String, baseUrl: String, apiKey: String) {
        scope.launch {
            repo.saveProfile(id, name, baseUrl, apiKey)
                .onSuccess { list -> updateVault { it.copy(loadError = null, profiles = list) } }
                .onFailure { err ->
                    updateVault { it.copy(loadError = err.message ?: "Save failed") }
                }
        }
    }

    fun delete(id: String) {
        scope.launch {
            repo.deleteProfile(id)
                .onSuccess { list -> updateVault { it.copy(loadError = null, profiles = list) } }
                .onFailure { err ->
                    updateVault { it.copy(loadError = err.message ?: "Delete failed") }
                }
        }
    }

    fun test(profile: VaultProfileUi) {
        setStatus(profile.id, VaultTestStatus.Testing)
        scope.launch {
            setStatus(profile.id, repo.testEndpoint(profile.baseUrl, profile.apiKey))
        }
    }

    private fun setStatus(profileId: String, status: VaultTestStatus) {
        updateVault { it.copy(testStatusById = it.testStatusById + (profileId to status)) }
    }
}
