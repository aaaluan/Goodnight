package com.jinye.haomian.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jinye.haomian.ui.theme.LocalGoodnightPalette

private val DialogMaxWidth = 420.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val state = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)
    val shape = RoundedCornerShape(32.dp)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = shape,
            color = palette.surface,
            contentColor = palette.textPrimary,
            modifier = Modifier.widthIn(max = DialogMaxWidth).fillMaxWidth().border(1.dp, palette.glassBorder, shape),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                )
                Spacer(Modifier.height(8.dp))
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = palette.surfaceVariant,
                        clockDialSelectedContentColor = palette.onPrimary,
                        clockDialContentColor = palette.textPrimary,
                        selectorColor = palette.primary,
                        timeSelectorSelectedContainerColor = palette.primary.copy(alpha = 0.22f),
                        timeSelectorContainerColor = palette.surfaceVariant,
                        timeSelectorSelectedContentColor = palette.textPrimary,
                        timeSelectorContentColor = palette.textPrimary,
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消", color = palette.textSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onConfirm(state.hour, state.minute) }, shape = RoundedCornerShape(50)) {
                        Text("确定")
                    }
                }
            }
        }
    }
}
