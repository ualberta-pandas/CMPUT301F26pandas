package com.example.campsiteapp

import com.example.campsiteapp.controller.QrCodeService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test


class QrCodeServiceTest {

    @Test
    fun campsiteIdFrom_generatedPayload_returnsTheSameId() {
        val payload = QrCodeService.payloadFor("campsiteA")

        assertEquals("campsiteA", QrCodeService.campsiteIdFrom(payload))
    }

    @Test
    fun campsiteIdFrom_someOtherQrCode_returnsNull() {
        assertNull(QrCodeService.campsiteIdFrom("https://example.com/menu"))
    }

    @Test
    fun campsiteIdFrom_nothingScanned_returnsNull() {
        assertNull(QrCodeService.campsiteIdFrom(null))
    }

    @Test
    fun campsiteIdFrom_prefixWithNoId_returnsNull() {
        assertNull(QrCodeService.campsiteIdFrom(QrCodeService.payloadFor("")))
    }
}