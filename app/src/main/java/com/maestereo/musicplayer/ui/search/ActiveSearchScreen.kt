package com.maestereo.musicplayer.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.maestereo.musicplayer.R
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
        if (uiState.noMatch) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.active_search_no_match),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
