package com.example.campsiteapp.model

import androidx.compose.runtime.mutableStateListOf
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore

class ReservationDatabase {

    private val db = Firebase.firestore
    private val reservationsRef = db.collection("reservations")
    private val _reservations = mutableStateListOf<Reservation>()

    init {
        reservationsRef.addSnapshotListener { snapshots, error ->
            if (error != null) {
                return@addSnapshotListener
            }

            _reservations.clear()

            snapshots?.documents?.forEach { document ->
                val reservation = document.toObject(Reservation::class.java)
                if (reservation != null) {
                    _reservations.add(reservation.copy(id = document.id))
                }
            }
        }
    }

    val reservations: List<Reservation>
        get() = _reservations

    /** Saves [reservation] as a new document and returns the document's id. */
    fun addReservation(reservation: Reservation): String {
        val document = reservationsRef.document()
        document.set(
            mapOf(
                "campsiteId" to reservation.campsiteId,
                "entrantId" to reservation.entrantId,
                "lotteryId" to reservation.lotteryId,
                "startDate" to reservation.startDate,
                "endDate" to reservation.endDate,
                "campsite" to reservation.campsite,
                "status" to reservation.status,
                "guestCount" to reservation.guestCount
            )
        )
        return document.id
    }

    fun updateStatus(id: String, newStatus: ReservationStatus) {
        reservationsRef.document(id).update("status", newStatus.name)
    }

    fun deleteReservation(id: String) {
        reservationsRef.document(id).delete()
    }

    /** Fetches the accepted reservations made from lottery [lotteryId] and passes them to [onResult]. */
    fun getAcceptedForLottery(lotteryId: String, onResult: (List<Reservation>) -> Unit) {
        reservationsRef
            .whereEqualTo("lotteryId", lotteryId)
            .whereEqualTo("status", ReservationStatus.ACCEPTED.name)
            .get()
            .addOnSuccessListener { result ->
                onResult(result.documents.mapNotNull { doc ->
                    doc.toObject(Reservation::class.java)?.copy(id = doc.id)
                })
            }
    }

}