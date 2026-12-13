package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CreatorProfile
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.remote.UiState
import com.example.data.remote.unwrapFirestoreMessage
import com.example.data.repository.PulseRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PostDetailViewModel(
    private val repository: PulseRepository,
    postId: String,
    currentUserId: String
) : ViewModel() {

    val postState: StateFlow<UiState<Post?>> =
        repository.observePost(postId)
            .asUiState("Failed to load post")

    val commentsState: StateFlow<UiState<List<PostComment>>> =
        repository.observePostComments(postId)
            .asUiState("Failed to load comments")

    val isLikedState: StateFlow<UiState<Boolean>> =
        repository.observeUserLike(postId, currentUserId)
            .asUiState("Failed to check reaction state")

    private val _commentError = MutableStateFlow<String?>(null)
    val commentError: StateFlow<String?> = _commentError.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    fun submitComment(post: Post, authorProfile: CreatorProfile, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _isSubmitting.value = true
            _commentError.value = null
            repository.addComment(post, authorProfile, text)
                .onSuccess { _isSubmitting.value = false }
                .onFailure { err ->
                    _isSubmitting.value = false
                    _commentError.value = err.unwrapFirestoreMessage("Failed to post comment")
                }
        }
    }

    private fun <T> Flow<T>.asUiState(fallback: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("PostDetailVM", fallback, rootError)
                emit(UiState.Error(rootError.message ?: fallback))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
}
