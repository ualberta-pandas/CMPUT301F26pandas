package com.example.campsiteapp.view.components

import android.widget.Toast
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.campsiteapp.controller.QrCodeService

/**
 *
 */
@Composable
fun QrScannerButton(
    onCampsiteScanned: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Button(
        modifier = modifier.testTag("qrScannerButton"),
        onClick = {
            QrCodeService().scanForCampsite(
                context = context,
                onCampsiteId = onCampsiteScanned,
                onProblem = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
            )
        }
    ) {
        Text("Scan QR Code")
    }
}