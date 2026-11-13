package com.maestereo.musicplayer.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.maestereo.musicplayer.R

@Composable
fun MusicSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(text = stringResource(R.string.search_label)) },
        placeholder = { Text(text = stringResource(R.string.search_placeholder)) },
        singleLine = true,
        enabled = enabled,
    )
}
