package com.example.campsiteapp.controller
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/**
 * Controller for all QR code related functionality
 */
class QrCodeService {

    /**
     * Generates a QR code for a campsite
     *
     * @param text Campsite URL
     * @return Bitmap of the QR code
     */
    fun generateQRCode(text: String): Bitmap {

        val writer = QRCodeWriter()

        val bitMatrix = writer.encode(
            text,
            BarcodeFormat.QR_CODE,
            512,
            512
        )

        val bitmap = createBitmap(512, 512, Bitmap.Config.RGB_565)

        for (x in 0 until 512) {
            for (y in 0 until 512) {
                bitmap[x, y] = if (bitMatrix[x, y]) android.graphics.Color.BLACK
                else android.graphics.Color.WHITE
            }
        }

        return bitmap
    }

    companion object {
        private const val PREFIX = "campsiteapp://campsite/"

        fun payloadFor(campsiteId: String): String = PREFIX + campsiteId

        fun campsiteIdFrom(scannedText: String?): String? =
            scannedText
                ?.takeIf { it.startsWith(PREFIX) }
                ?.removePrefix(PREFIX)
                ?.takeIf { it.isNotBlank() }
    }

    fun saveToGallery(context: Context, bitmap: Bitmap, name: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return false
        }

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/CampsiteQR")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false

        return try {
            val written = resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: false

            if (!written) {
                resolver.delete(uri, null, null)
                return false
            }

            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            false
        }
    }

    /**
     *
     */
    fun scanForCampsite(
        context: Context,
        onCampsiteId: (String) -> Unit,
        onProblem: (String) -> Unit
    ) {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()

        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { barcode ->
                val campsiteId = campsiteIdFrom(barcode.rawValue)
                if(campsiteId == null) {
                    onProblem("Invalid QR code: Not a Campsite Code")
                } else {
                    onCampsiteId(campsiteId)
                }
            }
            .addOnFailureListener {
                onProblem("Error scanning QR code. Please Try Again.")
            }
    }
}