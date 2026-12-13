package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CreatorProfile
import com.example.data.model.FollowerRecord
import com.example.data.model.Post
import com.example.data.remote.UiState
import com.example.data.repository.PulseRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class CreatorSpotlightViewModel(
    repository: PulseRepository,
    creatorId: String
) : ViewModel() {

    val creatorProfile: StateFlow<UiState<CreatorProfile?>> =
        repository.observeCreatorProfile(creatorId)
            .asUiState("Failed to load creator profile")

    val creatorPosts: StateFlow<UiState<List<Post>>> =
        repository.observeCreatorPublicPosts(creatorId)
            .asUiState("Failed to load creator feed")

    val creatorFollowers: StateFlow<UiState<List<FollowerRecord>>> =
        repository.observeCreatorFollowers(creatorId)
            .asUiState("Failed to load followers")

    private fun <T> Flow<T>.asUiState(fallback: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("SpotlightVM", fallback, rootError)
                emit(UiState.Error(rootError.message ?: fallback))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
}
