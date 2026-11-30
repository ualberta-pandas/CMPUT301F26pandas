package com.example.campsiteapp

import com.example.campsiteapp.data.ProfileDatabase
import com.example.campsiteapp.model.User
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class ProfileTests {
    private lateinit var mockDb: FirebaseFirestore
    private lateinit var mockCollection: CollectionReference
    private lateinit var mockDocument: DocumentReference
    private lateinit var mockSnapshot: DocumentSnapshot
    private lateinit var profileDatabase: ProfileDatabase
    private var deviceId = "TestDeviceId"

    @Before
    fun setup (){

        mockDb = mockk()
        mockCollection = mockk()
        mockDocument = mockk()
        mockSnapshot = mockk()
        val mockListenerRegistration = mockk<ListenerRegistration>(relaxed = true)


        every { mockDb.collection("profiles") } returns mockCollection
        every { mockCollection.document(deviceId) } returns mockDocument

        every {
            mockCollection.addSnapshotListener(any<EventListener<QuerySnapshot>>())
        } returns mockListenerRegistration

        profileDatabase = ProfileDatabase(mockDb)

    }

    @Test
    fun getProfileSuccess() = runTest {
        val expectedProfile = User()
        expectedProfile.deviceId = deviceId

        every {mockSnapshot.exists()} returns true

        every { mockSnapshot.toObject(User::class.java) } returns expectedProfile
        every { mockDocument.get() } returns Tasks.forResult(mockSnapshot)

        val actualProfile = profileDatabase.getProfile(deviceId)
        assertEquals(expectedProfile,actualProfile)
    }

    @Test
    fun getProfileFailure() = runTest {
        every {mockSnapshot.exists()} returns false
        every { mockDocument.get() } returns Tasks.forResult(mockSnapshot)

        val actualProfile = profileDatabase.getProfile(deviceId)
        assertNull(actualProfile)
    }

    @Test
    fun addProfileSuccess() = runTest {
        val profileToAdd = User()
        profileToAdd.deviceId = deviceId

        every { mockDocument.set(any()) } returns Tasks.forResult(null)
        profileDatabase.addProfile(profileToAdd)

        verify ( exactly  = 1 ) {
            mockCollection.document(deviceId)
        }
        verify ( exactly  = 1 ) {
            mockDocument.set(profileToAdd)
        }
    }

    @Test
    fun addProfileFailureOnEmptyDeviceId() = runTest {
        val profileToAdd = User()
        profileToAdd.deviceId = ""

        profileDatabase.addProfile(profileToAdd)

        verify ( exactly  = 0) {
            mockCollection.document(any())
        }
        verify ( exactly  = 0 ) {
            mockDocument.set(profileToAdd)
        }
    }

    @Test
    fun updateProfileSuccess() = runTest {
        val replacementProfile = User()
        replacementProfile.deviceId = deviceId

        every { mockDocument.set(any()) } returns Tasks.forResult(null)
        profileDatabase.updateProfile(deviceId,replacementProfile)

        verify ( exactly  = 1 ) {
            mockCollection.document(deviceId)
        }
        verify ( exactly  = 1 ) {
            mockDocument.set(replacementProfile)
        }

    }

    @Test
    fun updateProfileFailureOnEmptyDeviceId() = runTest {
        val replacementProfile = User()
        replacementProfile.deviceId = deviceId
        val replacementProfileDeviceId = ""

        profileDatabase.updateProfile(replacementProfileDeviceId,replacementProfile)

        verify ( exactly  = 0) {
            mockCollection.document(any())
        }
        verify ( exactly  = 0 ) {
            mockDocument.set(replacementProfile)
        }
    }

    @Test
    fun deleteProfileSuccess() = runTest {
        val profileToDelete = User()
        profileToDelete.deviceId = deviceId

        every { mockDocument.delete()} returns Tasks.forResult(null)
        profileDatabase.deleteProfile(profileToDelete)

        verify ( exactly  = 1 ) {
            mockCollection.document(deviceId)
        }
        verify ( exactly  = 1 ) {
            mockDocument.delete()
        }

    }

    @Test
    fun deleteProfileFailureOnEmptyDeviceId() = runTest {
        val profileToDelete = User()
        profileToDelete.deviceId = ""

        profileDatabase.deleteProfile(profileToDelete)

        verify ( exactly  = 0) {
            mockCollection.document(any())
        }
        verify ( exactly  = 0 ) {
            mockDocument.delete()
        }
    }
}