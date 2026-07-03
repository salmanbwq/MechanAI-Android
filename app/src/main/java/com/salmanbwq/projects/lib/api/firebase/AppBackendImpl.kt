package com.salmanbwq.projects.lib.api.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.salmanbwq.projects.lib.api.firebase.data.DtcRecord
import com.salmanbwq.projects.lib.api.firebase.data.DriveSnapshot
import com.salmanbwq.projects.lib.api.firebase.data.DrivingSession
import com.salmanbwq.projects.lib.api.firebase.data.UserInfo
import com.salmanbwq.projects.lib.api.firebase.data.Vehicle
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

internal class AppBackendImpl(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AppBackend {


    private fun uidOrThrow(): String =
        auth.currentUser?.uid ?: error("User not logged in")

    private fun vehiclesCol() =
        firestore.collection("users")
            .document(uidOrThrow())
            .collection("vehicles")

    private fun sessionsCol(vin: String) =
        firestore.collection("users")
            .document(uidOrThrow())
            .collection("vehicles")
            .document(vin)
            .collection("sessions")


    override suspend fun logIn(email: String, password: String): Result<Unit> = runCatching {
        auth.signInWithEmailAndPassword(email, password).await()
        Unit
    }

    override suspend fun register(email: String, password: String): Result<Unit> = runCatching {
        auth.createUserWithEmailAndPassword(email, password).await()
        Unit
    }

    override suspend fun signInWithGoogle(idToken: String): Result<Unit> = runCatching {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).await()
        Unit
    }

    override suspend fun logOut(): Result<Unit> = runCatching { auth.signOut() }

    override fun isLogged(): Boolean = auth.currentUser?.isAnonymous == false

    override suspend fun currentUserId(): String? = auth.currentUser?.uid


    override suspend fun getUserInfo(): Result<List<UserInfo>> = runCatching {
        firestore.collection("users")
            .document(uidOrThrow())
            .collection("info")
            .get().await()
            .documents
            .mapNotNull { it.toObject(UserInfo::class.java) }
    }

    override suspend fun addUser(user: UserInfo) {
        firestore.collection("users")
            .document(uidOrThrow())
            .collection("info")
            .add(user).await()
    }

    override suspend fun getCurrentUserInfo(): Result<UserInfo> = runCatching {
        val snap = firestore.collection("users")
            .document(uidOrThrow())
            .collection("info")
            .limit(1).get().await()
        snap.documents.firstOrNull()?.toObject(UserInfo::class.java)
            ?: error("Profile not found")
    }


    override suspend fun getVehicles(): Result<List<Vehicle>> = runCatching {
        vehiclesCol().get().await().documents.mapNotNull { it.toObject(Vehicle::class.java) }
    }

    override suspend fun addVehicle(vehicle: Vehicle): Result<Unit> = runCatching {
        vehiclesCol().document(vehicle.vin).set(vehicle).await()
    }

    override suspend fun deleteVehicle(id: String): Result<Unit> = runCatching {
        vehiclesCol().document(id).delete().await()
    }


    override suspend fun saveDtcRecord(vin: String, codes: List<String>): Result<Unit> =
        runCatching {
            val now = System.currentTimeMillis()
            val dateStr =
                SimpleDateFormat("dd/MM/yyyy HH:mm",
                    Locale.getDefault()).format(Date(now))
            val record = DtcRecord(
                id = now.toString(),
                vin = vin,
                codes = codes,
                timestamp = now,
                scanDate = dateStr
            )
            vehiclesCol().document(vin).collection("dtc_history")
                .document(now.toString())
                .set(record).await()
        }

    override suspend fun getDtcHistory(vin: String): Result<List<DtcRecord>> = runCatching {
        vehiclesCol().document(vin).collection("dtc_history")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get().await().documents
            .mapNotNull { it.toObject(DtcRecord::class.java) }
    }


    override suspend fun saveSession(session: DrivingSession): Result<Unit> = runCatching {
        sessionsCol(session.vin).document(session.id).set(session).await()
    }

    override suspend fun saveSnapshot(sessionId: String, snapshot: DriveSnapshot): Result<Unit> =
        runCatching {
            val vin = sessionId.substringBefore("_")
            sessionsCol(vin).document(sessionId).collection("snapshots")
                .document(snapshot.timestamp.toString()).set(snapshot).await()
        }

    override suspend fun getSessions(vin: String): Result<List<DrivingSession>> = runCatching {
        sessionsCol(vin).orderBy("startTime", Query.Direction.DESCENDING)
            .get().await().documents
            .mapNotNull { it.toObject(DrivingSession::class.java) }
    }

    override suspend fun getSnapshots(vin: String, sessionId: String): Result<List<DriveSnapshot>> =
        runCatching {
            sessionsCol(vin).document(sessionId).collection("snapshots")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .get().await().documents
                .mapNotNull { it.toObject(DriveSnapshot::class.java) }
        }

    override suspend fun getSessionsInRange(
        vin: String,
        fromTime: Long,
        toTime: Long
    ): Result<List<DrivingSession>> = runCatching {
        sessionsCol(vin)
            .whereGreaterThanOrEqualTo("startTime", fromTime)
            .whereLessThanOrEqualTo("startTime", toTime)
            .orderBy("startTime", Query.Direction.DESCENDING)
            .get().await().documents
            .mapNotNull { it.toObject(DrivingSession::class.java) }
    }
}