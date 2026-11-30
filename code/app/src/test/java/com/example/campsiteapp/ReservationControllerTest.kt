package com.example.campsiteapp

import android.util.Log
import com.example.campsiteapp.controller.ReservationController
import com.example.campsiteapp.model.Reservation
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.firestore
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import java.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ReservationControllerTest {

    private val query = mockk<Query>()
    private val batch = mockk<WriteBatch>(relaxed = true)
    private val registration = mockk<ListenerRegistration>(relaxed = true)
    private val getTask = mockk<Task<QuerySnapshot>>()
    private val listener = slot<EventListener<QuerySnapshot>>()
    private val onSuccess = slot<OnSuccessListener<in QuerySnapshot>>()

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.e(any(), any(), any()) } returns 0
        mockkStatic("com.google.firebase.firestore.FirestoreKt")

        val collection = mockk<CollectionReference>()
        val db = mockk<FirebaseFirestore>()
        every { Firebase.firestore } returns db
        every { db.collection("reservations") } returns collection
        every { db.batch() } returns batch
        every { collection.whereEqualTo(any<String>(), any()) } returns query
        every { query.whereIn(any<String>(), any<List<Any>>()) } returns query
        every { query.addSnapshotListener(capture(listener)) } returns registration
        every { query.get() } returns getTask
        every { getTask.addOnSuccessListener(capture(onSuccess)) } returns getTask
        every { getTask.addOnFailureListener(any()) } returns getTask
    }

    @After
    fun tearDown() = unmockkAll()

    private fun doc(id: String, status: String? = null, end: String? = null): DocumentSnapshot {
        val d = mockk<DocumentSnapshot>()
        every { d.id } returns id
        every { d.getString("status") } returns status
        every { d.getString("endDate") } returns end
        every { d.reference } returns mockk<DocumentReference>()
        every { d.toObject(Reservation::class.java) } returns Reservation()
        return d
    }

    private fun snapshot(vararg docs: DocumentSnapshot): QuerySnapshot {
        val s = mockk<QuerySnapshot>()
        every { s.documents } returns docs.toList()
        return s
    }

    private fun day(offset: Long) = LocalDate.now().plusDays(offset).toString()

    @Test
    fun snapshot_fillsListWithDocumentIds() {
        val c = ReservationController("e1")
        listener.captured.onEvent(snapshot(doc("a"), doc("b")), null)
        assertEquals(listOf("a", "b"), c.pastReservations.map { it.id })
    }

    @Test
    fun newSnapshot_replacesOldList() {
        val c = ReservationController("e1")
        listener.captured.onEvent(snapshot(doc("a"), doc("b")), null)
        listener.captured.onEvent(snapshot(doc("c")), null)
        assertEquals(listOf("c"), c.pastReservations.map { it.id })
    }

    @Test
    fun badDocument_isSkipped() {
        val c = ReservationController("e1")
        val bad = doc("bad")
        every { bad.toObject(Reservation::class.java) } returns null
        listener.captured.onEvent(snapshot(doc("good"), bad), null)
        assertEquals(listOf("good"), c.pastReservations.map { it.id })
    }

    @Test
    fun error_keepsOldList() {
        val c = ReservationController("e1")
        listener.captured.onEvent(snapshot(doc("a")), null)
        listener.captured.onEvent(null, mockk<FirebaseFirestoreException>(relaxed = true))
        assertEquals(listOf("a"), c.pastReservations.map { it.id })
    }

    @Test
    fun stop_removesListenerOnce() {
        val c = ReservationController("e1")
        c.stop()
        c.stop()
        verify(exactly = 1) { registration.remove() }
    }

    @Test
    fun acceptedAndEnded_isCompleted() {
        ReservationController("e1")
        val d = doc("a", "ACCEPTED", day(-1))
        val ref = d.reference
        onSuccess.captured.onSuccess(snapshot(d))
        verify { batch.update(ref, "status", "COMPLETED") }
        verify(exactly = 1) { batch.commit() }
    }

    @Test
    fun otherReservations_areNotChanged() {
        ReservationController("e1")
        onSuccess.captured.onSuccess(
            snapshot(
                doc("future", "ACCEPTED", day(1)),
                doc("today", "ACCEPTED", day(0)),
                doc("cancelled", "CANCELLED", day(-1)),
                doc("badDate", "ACCEPTED", "oops"),
                doc("noDate", "ACCEPTED", null)
            )
        )
        verify(exactly = 0) { batch.commit() }
    }
}