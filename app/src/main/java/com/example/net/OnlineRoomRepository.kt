package com.example.net

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = FirebaseAuth.getInstance().currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class OnlineRoomDoc(
    @DocumentId val docId: String = "",
    val roomCode: String = "",
    val roomName: String = "",
    val hostUid: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val status: String = "WAITING",
    val betrayalEnabled: Boolean = false,
    val snapshotJson: String = "{}",
    val revision: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomActionDoc(
    @DocumentId val docId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val hostUid: String = "",
    val actionType: String = "",
    val payloadJson: String = "",
    val processed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Online multiplayer room repository backed by the provisioned named Firestore database.
 * Uses 1 room doc per campaign (1 write per turn) to stay well within the free Spark tier.
 */
class OnlineRoomRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para usar salas por internet.")

    fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString { repeat(6) { append(chars[Random.nextInt(chars.length)]) } }
    }

    suspend fun createRoom(
        roomName: String,
        hostName: String,
        betrayalEnabled: Boolean,
        snapshotJson: String
    ): Result<OnlineRoomDoc> {
        val code = generateRoomCode()
        var path = "rooms/$code"
        return try {
            val uid = requireUserId()
            val safeRoomName = roomName.trim().take(40).ifBlank { "Búnker-86" }
            val safeHostName = hostName.trim().take(30).ifBlank { "Anfitrión" }
            val ref = db.collection("rooms").document(code)
            path = ref.path
            val payload = mapOf(
                "roomCode" to code,
                "roomName" to safeRoomName,
                "hostUid" to uid,
                "memberUids" to listOf(uid),
                "memberNames" to listOf(safeHostName),
                "status" to "WAITING",
                "betrayalEnabled" to betrayalEnabled,
                "snapshotJson" to snapshotJson.take(340_000),
                "revision" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                OnlineRoomDoc(
                    docId = code,
                    roomCode = code,
                    roomName = safeRoomName,
                    hostUid = uid,
                    memberUids = listOf(uid),
                    memberNames = listOf(safeHostName),
                    status = "WAITING",
                    betrayalEnabled = betrayalEnabled,
                    snapshotJson = snapshotJson,
                    revision = 0L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(rawCode: String, playerName: String): Result<OnlineRoomDoc> {
        val code = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 4..10) { "El código de sala debe tener 6 caracteres." }
            val ref = db.collection("rooms").document(code)
            val snap = ref.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("No se encontró ninguna sala con el código $code."))
            }
            val data = snap.data ?: return Result.failure(IllegalStateException("Sala vacía o inválida."))
            val status = data["status"] as? String ?: "WAITING"
            val memberUids = (data["memberUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            val memberNames = (data["memberNames"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            if (uid !in memberUids) {
                if (status != "WAITING") {
                    return Result.failure(IllegalStateException("La partida $code ya comenzó."))
                }
                if (memberUids.size >= 4) {
                    return Result.failure(IllegalStateException("La sala $code ya tiene 4 jugadores humanos."))
                }
                val safeName = playerName.trim().take(30).ifBlank { "Sobreviviente" }
                ref.update(
                    mapOf(
                        "memberUids" to (memberUids + uid),
                        "memberNames" to (memberNames + safeName),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val room = snap.toObject(OnlineRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: OnlineRoomDoc(
                    docId = code,
                    roomCode = code,
                    roomName = data["roomName"] as? String ?: "Búnker",
                    hostUid = data["hostUid"] as? String ?: "",
                    memberUids = if (uid in memberUids) memberUids else memberUids + uid,
                    memberNames = if (uid in memberUids) memberNames else memberNames + playerName,
                    status = status,
                    betrayalEnabled = data["betrayalEnabled"] as? Boolean ?: false,
                    snapshotJson = data["snapshotJson"] as? String ?: "{}",
                    revision = (data["revision"] as? Number)?.toLong() ?: 0L
                )
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeRoom(roomCode: String): Flow<OnlineRoomDoc?> = flow {
        val uid = requireUserId()
        val code = roomCode.trim().uppercase()
        val path = "rooms/$code"
        emitAll(
            db.collection("rooms").document(code)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(OnlineRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyRooms(): Flow<List<OnlineRoomDoc>> = flow {
        val uid = requireUserId()
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(OnlineRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun pushRoomSnapshot(
        roomCode: String,
        status: String,
        snapshotJson: String,
        nextRevision: Long
    ): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "status" to status,
                    "snapshotJson" to snapshotJson.take(340_000),
                    "revision" to nextRevision,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendAction(
        roomCode: String,
        hostUid: String,
        senderName: String,
        actionType: String,
        payloadJson: String
    ): Result<Unit> {
        val code = roomCode.trim().uppercase()
        var path = "rooms/$code/actions"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(code).collection("actions").document()
            path = ref.path
            val payload = mapOf(
                "senderUid" to uid,
                "senderName" to senderName.trim().take(40).ifBlank { "Jugador" },
                "hostUid" to hostUid,
                "actionType" to actionType.take(40),
                "payloadJson" to payloadJson.take(15_500),
                "processed" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeHostPendingActions(roomCode: String): Flow<List<RoomActionDoc>> = flow {
        val uid = requireUserId()
        val code = roomCode.trim().uppercase()
        val path = "rooms/$code/actions"
        emitAll(
            db.collection("rooms").document(code).collection("actions")
                .whereEqualTo("hostUid", uid)
                .whereEqualTo("processed", false)
                .snapshots()
                .map { snap -> snap.toObjects(RoomActionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun markActionProcessed(roomCode: String, actionId: String): Result<Unit> {
        val path = "rooms/$roomCode/actions/$actionId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).collection("actions").document(actionId)
                .update(mapOf("processed" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
