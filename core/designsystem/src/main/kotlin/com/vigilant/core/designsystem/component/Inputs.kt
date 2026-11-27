package com.vigilant.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.model.InstalledApp

@Composable
fun VigilantTextField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, isError: Boolean = false) {
    val c = Vigilant.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.accent,
            unfocusedBorderColor = c.outline,
            focusedLabelColor = c.accent,
            unfocusedLabelColor = c.textSecondary,
            cursorColor = c.accent,
            focusedContainerColor = c.surface,
            unfocusedContainerColor = c.surface,
        ),
    )
}

/** Paged app picker in a bottom sheet. Shared by "never kill" and preset keep-lists. */
@Composable
fun AppPickerSheet(
    title: String,
    apps: LazyPagingItems<InstalledApp>,
    onPick: (InstalledApp) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Vigilant.colors
    VigilantBottomSheet(onDismiss = onDismiss) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.text)
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 480.dp)) {
            items(count = apps.itemCount, key = apps.itemKey { it.packageName }) { i ->
                apps[i]?.let { app ->
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { onPick(app) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppAvatar(app.label, app.packageName, size = 36.dp)
                        Text(app.label, style = MaterialTheme.typography.bodyLarge, color = c.text)
                    }
                }
            }
        }
        VigilantButton("Fechar", onDismiss, tone = ButtonTone.Outline, modifier = Modifier.fillMaxWidth())
    }
}
