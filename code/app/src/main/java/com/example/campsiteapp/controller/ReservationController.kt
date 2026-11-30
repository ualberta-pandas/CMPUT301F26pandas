/*
 * Provides an entrant's past reservations from the Firestore "reservations"
 * collection.
 *
 * Outstanding issues:
 * - Active reservations and offers are not implemented yet.
 * - Queries Firestore directly until a ReservationDatabase exists.
 */
package com.example.campsiteapp.controller

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationStatus
import com.example.campsiteapp.view.PastReservationsScreen
import com.google.firebase.Firebase
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Loads the past reservations of one entrant and keeps them up to date.
 *
 * @param entrantId device ID of the entrant whose reservations are loaded.
 */
class ReservationController(entrantId: String) {

    private val _pastReservations = mutableStateListOf<Reservation>()

    /** The entrant's completed, cancelled, rejected and expired reservations. */
    val pastReservations: List<Reservation>
        get() = _pastReservations

    val pastStatuses = listOf(
        ReservationStatus.COMPLETED,
        ReservationStatus.CANCELLED,
        ReservationStatus.REJECTED,
        ReservationStatus.EXPIRED
    ).map { it.name }

    private val openStatuses = listOf(
        ReservationStatus.ACCEPTED
    ).map { it.name }

    private var listener: ListenerRegistration? = null

    init {
        completeFinishedReservations(entrantId)
        startListening(entrantId)
    }

    /** Kept so existing callers still compile. The listener already starts in init. */
    fun preload() {
        // Nothing to do.
    }

    /** Stops listening for changes. Call this when the screen or owner is destroyed. */
    fun stop() {
        listener?.remove()
        listener = null
    }

    private fun startListening(entrantId: String) {
        listener = Firebase.firestore.collection("reservations")
            .whereEqualTo("entrantId", entrantId)
            .whereIn("status", pastStatuses)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.e("ReservationController", "Could not load past reservations", error)
                    return@addSnapshotListener
                }

                val loaded = snapshots?.documents?.mapNotNull { document ->
                    document.toObject(Reservation::class.java)?.copy(id = document.id)
                } ?: emptyList()

                _pastReservations.clear()
                _pastReservations.addAll(loaded)
            }
    }

    private fun completeFinishedReservations(entrantId: String) {
        val db = Firebase.firestore
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        db.collection("reservations")
            .whereEqualTo("entrantId", entrantId)
            .get()
            .addOnSuccessListener { snapshots ->
                val now = LocalDate.now()
                val batch = db.batch()
                var changed = 0

                for (document in snapshots.documents) {
                    val status = document.getString("status")

                    val endDate = try {
                        document.getString("endDate")?.let { LocalDate.parse(it, formatter) }
                    } catch (e: DateTimeParseException) {
                        null
                    }

                    if (status in openStatuses && endDate != null && endDate.isBefore(now)) {
                        batch.update(
                            document.reference,
                            "status",
                            ReservationStatus.COMPLETED.name
                        )
                        changed++
                    }
                }

                if (changed > 0) {
                    batch.commit().addOnFailureListener { e ->
                        Log.e("ReservationController", "Could not complete reservations", e)
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e("ReservationController", "Could not check reservations", e)
            }
    }

}