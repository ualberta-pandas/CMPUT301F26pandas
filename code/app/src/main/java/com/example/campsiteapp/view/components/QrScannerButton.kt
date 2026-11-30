package com.example.campsiteapp.view.components

import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.campsiteapp.controller.EntrantCampsiteController
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

@Composable
fun QrScannerButton(
    modifier: Modifier = Modifier,
    onScanned: ((String) -> Unit)? = null
) {
    val context = LocalContext.current

    val scanner = remember(context) {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        GmsBarcodeScanning.getClient(context, options)
    }

    IconButton(
        modifier = modifier.testTag("qrScannerButton"),
        onClick = {
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    val raw = barcode.rawValue ?: return@addOnSuccessListener
                    if (onScanned != null) {
                        onScanned(raw)
                    } else {
                        EntrantCampsiteController.openScannedCampsite(context, raw) {
                            Toast.makeText(context, "Campsite not found", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(
                        context,
                        "QR scan failed: ${e.localizedMessage ?: "Try again"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }
    ) {
        Icon(
            imageVector = Icons.Default.QrCodeScanner,
            contentDescription = "Scan QR Code"
        )
    }
}