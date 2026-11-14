package com.maestereo.musicplayer.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.maestereo.musicplayer.R
import com.maestereo.musicplayer.music.search.MusicSearchEngine
import com.maestereo.musicplayer.ui.library.ActiveSearchUiState

@Composable
fun ActiveSearchScreen(
    uiState: ActiveSearchUiState,
    isLibraryLoading: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val canSubmit = uiState.query.isNotBlank() && !uiState.isSubmitting && !isLibraryLoading
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.active_search_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.active_search_message),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedTextField(
            value = uiState.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.active_search_label)) },
            placeholder = { Text(stringResource(R.string.active_search_placeholder)) },
            singleLine = true,
            enabled = !isLibraryLoading && !uiState.isSubmitting,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                onDone = { if (canSubmit) onSubmit() },
            ),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth(),
            enabled = canSubmit,
        ) {
            Text(
                text = if (uiState.isSubmitting) {
                    stringResource(R.string.active_search_working)
                } else {
                    stringResource(R.string.active_search_action)
                },
            )
        }
        if (uiState.isRandomFallback) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.active_search_random_fallback),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (uiState.suggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.active_search_matches),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            uiState.suggestions.forEachIndexed { index, result ->
                ActiveSearchResultItem(result = result, isBestMatch = index == 0)
                if (index < uiState.suggestions.lastIndex) HorizontalDivider()
            }
        }
    }
}

@Composable
private fun ActiveSearchResultItem(
    result: MusicSearchEngine.SearchResult,
    isBestMatch: Boolean,
) {
    val artist = result.track.artist ?: stringResource(R.string.unknown_artist)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isBestMatch) {
                    stringResource(R.string.active_search_best_match)
                } else {
                    result.track.title
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (isBestMatch) {
                Text(
                    text = result.track.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                )
            }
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
