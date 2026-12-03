package com.poskelontong.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.poskelontong.app.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay

/**
 * Pencarian ringkas: saat tertutup hanya tampil ikon lup.
 * Saat diketuk, kolom pencarian terbuka dengan animasi halus dan langsung fokus.
 */
@Composable
fun ExpandableSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    startExpanded: Boolean = false
) {
    var expanded by rememberSaveable { mutableStateOf(startExpanded || query.isNotBlank()) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val reducedMotion = rememberReducedMotion()
    val enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandHorizontally()
    val exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkHorizontally()

    // Hasil scan barcode / pencarian dari luar otomatis membuka kolom.
    LaunchedEffect(query) {
        if (query.isNotBlank()) expanded = true
    }

    LaunchedEffect(expanded) {
        if (expanded) {
            if (!reducedMotion) delay(120)
            runCatching { focusRequester.requestFocus() }
        } else {
            keyboard?.hide()
        }
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd
    ) {
        AnimatedVisibility(
            visible = !expanded,
            enter = enter,
            exit = exit
        ) {
            IconButton(onClick = { expanded = true }) {
                Icon(Icons.Default.Search, contentDescription = "Buka pencarian")
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = enter,
            exit = exit
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(placeholder) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = {
                        if (query.isNotEmpty()) {
                            onQueryChange("")
                        } else {
                            expanded = false
                        }
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup pencarian")
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
            )
        }
    }
}
