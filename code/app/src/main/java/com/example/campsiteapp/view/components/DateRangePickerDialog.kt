package com.example.campsiteapp.view.components

import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import androidx.compose.material3.SelectableDates
import java.time.format.DateTimeFormatter


/**
 Helper function to convert the date to milliseconds. Used for comparison between other dates
 **/
private fun toMillis(s: String): Long? =
    listOf("yyyy-MM-dd", "dd/MM/yyyy").firstNotNullOfOrNull { p ->
        runCatching { LocalDate.parse(s, DateTimeFormatter.ofPattern(p)) }.getOrNull()
    }?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()

/**
Creates a standard format for the Entrant to pick a date, using the UI on the Wiki.
Quote AI for the colors and DatePickerDialog
 **/
@Composable
fun DateRangeDialog(
    startLimit: String,
    endLimit: String,
    onDismiss: () -> Unit,
    onConfirm: (start: String, end: String) -> Unit
) {

    val lo = toMillis(startLimit)
    val hi = toMillis(endLimit)
    val pickerState = rememberDateRangePickerState(
        initialDisplayedMonthMillis = lo,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) =
                (lo == null || utcTimeMillis >= lo) && (hi == null || utcTimeMillis <= hi)
        }
    )

    val colors = DatePickerDefaults.colors(
        containerColor = Color.White,
        selectedDayContainerColor = Color(0xFF2B2B2B),
        selectedDayContentColor = Color.White,
        dayInSelectionRangeContainerColor = Color(0xFFF1F1F1),
        dayInSelectionRangeContentColor = Color.Black,
        todayDateBorderColor = Color.Transparent
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = colors,
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B2B2B)),
                onClick = {
                    val s = pickerState.selectedStartDateMillis
                    val e = pickerState.selectedEndDateMillis
                    if (s != null && e != null) {
                        val fmt = { ms: Long -> Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString() }
                        onConfirm(fmt(s), fmt(e))
                    }
                    onDismiss()
                }
            ) { Text("Ok") }
        }
    ) {
        DateRangePicker(
            state = pickerState,
            colors = colors,
            title = null,
            headline = null,
            showModeToggle = false,
            modifier = Modifier.height(420.dp)
        )
    }
}