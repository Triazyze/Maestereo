package com.maestereo.musicplayer.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.maestereo.musicplayer.R
import com.maestereo.musicplayer.music.search.MusicSearchEngine
import com.maestereo.musicplayer.music.voice.VoiceRecognitionState
import com.maestereo.musicplayer.ui.library.ActiveSearchUiState

@Composable
fun ActiveSearchScreen(
    uiState: ActiveSearchUiState,
    isLibraryLoading: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onStartVoiceSearch: () -> Unit,
    onCancelVoiceSearch: () -> Unit,
) {
    val isListening = uiState.voiceRecognitionState == VoiceRecognitionState.Listening
    val canSubmit = uiState.query.isNotBlank() && !uiState.isSubmitting && !isLibraryLoading

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.active_search_voice_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.active_search_voice_message),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(modifier = Modifier.height(20.dp))
        IconButton(
            onClick = if (isListening) onCancelVoiceSearch else onStartVoiceSearch,
            modifier = Modifier
                .size(136.dp)
                .background(
                    color = if (isListening) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    shape = CircleShape,
                ),
            enabled = !isLibraryLoading,
        ) {
            Icon(
                painter = painterResource(
                    if (isListening) R.drawable.ic_close else R.drawable.ic_mic,
                ),
                contentDescription = stringResource(
                    if (isListening) R.string.voice_search_stop else R.string.voice_search_start,
                ),
                modifier = Modifier.size(60.dp),
                tint = if (isListening) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
            )
        }
        if (uiState.voiceRecognitionState.isVoiceSearchError()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(voiceStatus(uiState.voiceRecognitionState)),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        OutlinedTextField(
            value = uiState.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.active_search_label)) },
            placeholder = { Text(stringResource(R.string.active_search_placeholder)) },
            singleLine = true,
            enabled = !isLibraryLoading && !uiState.isSubmitting && !isListening,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                onDone = { if (canSubmit) onSubmit() },
            ),
            trailingIcon = {
                IconButton(
                    onClick = onSubmit,
                    enabled = canSubmit && !isListening,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_play),
                        contentDescription = stringResource(R.string.active_search_action),
                    )
                }
            },
        )
        if (uiState.isRandomFallback) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.active_search_random_fallback),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (uiState.suggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.active_search_matches),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            uiState.suggestions.forEachIndexed { index, result ->
                ActiveSearchResultItem(result = result)
                if (index < uiState.suggestions.lastIndex) HorizontalDivider()
            }
        }
    }
}

@Composable
private fun ActiveSearchResultItem(
    result: MusicSearchEngine.SearchResult,
) {
    val artist = result.track.artist ?: stringResource(R.string.unknown_artist)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = result.track.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = artist,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(
            text = stringResource(R.string.active_search_score, result.score),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

private fun voiceStatus(state: VoiceRecognitionState): Int = when (state) {
    VoiceRecognitionState.Unavailable -> R.string.voice_search_unavailable
    VoiceRecognitionState.NoSpeech -> R.string.voice_search_no_speech
    VoiceRecognitionState.Error -> R.string.voice_search_error
    VoiceRecognitionState.PermissionDenied -> R.string.voice_search_permission_denied
    VoiceRecognitionState.Idle,
    VoiceRecognitionState.Listening,
    -> error("Voice status is requested only for error states.")
}

private fun VoiceRecognitionState.isVoiceSearchError(): Boolean = when (this) {
    VoiceRecognitionState.Unavailable,
    VoiceRecognitionState.NoSpeech,
    VoiceRecognitionState.Error,
    VoiceRecognitionState.PermissionDenied,
    -> true

    VoiceRecognitionState.Idle,
    VoiceRecognitionState.Listening,
    -> false
}
