package com.example.campsiteapp.view.components

import android.content.Context
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.campsiteapp.controller.EntrantCampsiteController
import com.example.campsiteapp.controller.QrCodeService

/**
 * An icon button that launches Google's QR code scanner and opens the
 * scanned campsite's details screen.
 *
 * @param modifier layout modifier for the button
 */
@Composable
fun QrScannerIconButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    IconButton(
        modifier = modifier.testTag("scanQrButton"),
        onClick = {
            QrCodeService().scanForCampsite(
                context = context,
                onCampsiteId = { campsiteId ->
                    EntrantCampsiteController.openScannedCampsite(context,
                        campsiteId) {
                        showMessage(context, "That campsite no longer exists.")
                    }
                },
                onProblem = { showMessage(context, it) }
            )
        }
    ) {
        Icon(
            imageVector = Icons.Default.QrCodeScanner,
            contentDescription = "Scan campsite QR code"
        )
    }
}
private fun showMessage(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}