package com.example.campsiteapp.view.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.campsiteapp.view.CounterView

/**
    Composable for Entrant selecting the Guest Count. Implementer defines how the methods for
    dismissing the composable, and incrementing/decrementing the counts would look like
 **/
@Composable
fun GuestCountDialog(count: Int, onCountChange: (Int) -> Unit, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(shape = RoundedCornerShape(16.dp)) {
            Box(modifier = Modifier.padding(26.dp)) {
                CounterView(count = count, onCountChange = onCountChange, min = 1, max = 100)
            }
        }
    }
}