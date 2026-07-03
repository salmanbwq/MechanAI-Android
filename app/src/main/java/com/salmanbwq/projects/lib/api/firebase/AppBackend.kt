package com.salmanbwq.projects.lib.api.firebase

import com.salmanbwq.projects.lib.api.firebase.data.DtcRecord
import com.salmanbwq.projects.lib.api.firebase.data.DriveSnapshot
import com.salmanbwq.projects.lib.api.firebase.data.DrivingSession
import com.salmanbwq.projects.lib.api.firebase.data.UserInfo
import com.salmanbwq.projects.lib.api.firebase.data.Vehicle

interface AppBackend {

    // ── Auth ──────────────────────────────────────────────────────────────────
    suspend fun logIn(email: String, password: String): Result<Unit>
    suspend fun register(email: String, password: String): Result<Unit>
    suspend fun signInWithGoogle(idToken: String): Result<Unit>
    suspend fun logOut(): Result<Unit>
    fun isLogged(): Boolean
    suspend fun currentUserId(): String?

    suspend fun getUserInfo(): Result<List<UserInfo>>
    suspend fun addUser(user: UserInfo)
    suspend fun getCurrentUserInfo(): Result<UserInfo>

    suspend fun getVehicles(): Result<List<Vehicle>>
    suspend fun addVehicle(vehicle: Vehicle): Result<Unit>
    suspend fun deleteVehicle(id: String): Result<Unit>

    suspend fun saveDtcRecord(vin: String, codes: List<String>): Result<Unit>
    suspend fun getDtcHistory(vin: String): Result<List<DtcRecord>>

    suspend fun saveSession(session: DrivingSession): Result<Unit>
    suspend fun saveSnapshot(sessionId: String, snapshot: DriveSnapshot): Result<Unit>
    suspend fun getSessions(vin: String): Result<List<DrivingSession>>
    suspend fun getSnapshots(vin: String, sessionId: String): Result<List<DriveSnapshot>>
    suspend fun getSessionsInRange(vin: String, fromTime: Long, toTime: Long): Result<List<DrivingSession>>
}