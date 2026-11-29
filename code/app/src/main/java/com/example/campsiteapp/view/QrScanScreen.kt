package com.example.campsiteapp.view

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.example.campsiteapp.controller.QrCodeService
import android.widget.Toast
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment

/**
 * This class shows a QR code to show the current selected campsite details
 */
class QrScanScreen {

    /**
     * This function uses QrCodeGenerator to generate and show a QR code on the screen
     *
     * @param campsiteId is passed to this function to create a Qr code of it's details
     */
    @Composable
    fun QrScan(
        campsiteId: String
    ) {
        val qrCodeService = QrCodeService()
        val context = LocalContext.current

        val qrBitmap = remember {
            qrCodeService.generateQRCode(QrCodeService.payloadFor(campsiteId))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = "QR Code",
                modifier = Modifier.size(250.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(onClick = {
                val saved = qrCodeService.saveToGallery(
                    context,
                    qrBitmap,
                    "campsite-qr-$campsiteId"
                )
                Toast.makeText(
                    context,
                    if (saved) "Saved to Photos" else "Couldn't save the QR code",
                    Toast.LENGTH_SHORT
                ).show()
            }) { Text("Save to Photos") }
        }
    }
}