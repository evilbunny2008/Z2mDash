package com.odiousapps.z2mdash.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextOverflow

// Only a guard against building thousands of menu rows on a huge broker - the menu scrolls, and
// every match up to this shows (a cap of 8 hid e.g. a weather station's wind topics behind its others).
private const val MAX_SUGGESTIONS = 500

/**
 * An OutlinedTextField that offers [suggestions] containing what's typed so far (case ignored),
 * e.g. topics already seen on the broker. Typing stays free-form - a suggestion only fills the
 * field when picked. Matches at the start of an entry sort first.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestingTextField(
    value: String,
    onValueChange: (String) -> Unit,
    suggestions: List<String>,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    var focused by remember { mutableStateOf(false) }
    // Dismissed by picking or tapping outside; typing again reopens it.
    var dismissed by remember { mutableStateOf(false) }
    val needle = value.trim()
    val matches = remember(needle, suggestions) {
        suggestions.asSequence()
            .distinct()
            .filter { it.contains(needle, ignoreCase = true) && !it.equals(needle, ignoreCase = true) }
            .sortedWith(compareBy<String>({ !it.startsWith(needle, ignoreCase = true) }, { it.lowercase() }))
            .take(MAX_SUGGESTIONS)
            .toList()
    }
    val expanded = focused && !dismissed && matches.isNotEmpty()
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { dismissed = expanded }) {
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it); dismissed = false },
            label = label,
            placeholder = placeholder,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            modifier = modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                .onFocusChanged { focused = it.isFocused }
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { dismissed = true }) {
            matches.forEach { suggestion ->
                DropdownMenuItem(
                    text = { Text(suggestion, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = { onValueChange(suggestion); dismissed = true }
                )
            }
        }
    }
}
