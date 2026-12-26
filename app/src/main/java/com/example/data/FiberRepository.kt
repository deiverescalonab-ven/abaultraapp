package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val BOOTSTRAPPED_ADMIN_EMAIL = "deiver.escalonab@gmail.com"
private const val BOOTSTRAPPED_SUPERVISOR_EMAIL = "escalonab7@gmail.com"

class FiberRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de acceder a Firestore.")
    }

    private fun <T> observeUserSubcollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val path = "users/$userId/$collectionName"
        emitAll(
            db.collection("users").document(userId).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    // Supervisor/Admin-only list of all users (enforced by Firestore rules)
    fun observeAllUsers(requestingUid: String): Flow<List<UserProfile>> = flow {
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == requestingUid) {
                        handleFirestoreError(ex, OperationType.LIST, "users")
                    }
                    throw error
                }
        )
    }

    fun observeCentrals(userId: String): Flow<List<FiberCentral>> =
        observeUserSubcollection(userId, "centrals", FiberCentral::class.java)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeOdns(userId: String): Flow<List<FiberOdn>> =
        observeUserSubcollection(userId, "odns", FiberOdn::class.java)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeOnus(userId: String): Flow<List<FiberOnu>> =
        observeUserSubcollection(userId, "onus", FiberOnu::class.java)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeNodes(userId: String): Flow<List<FiberNode>> =
        observeUserSubcollection(userId, "nodes", FiberNode::class.java)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeFats(userId: String): Flow<List<FatTerminal>> =
        observeUserSubcollection(userId, "fats", FatTerminal::class.java)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeFatPorts(userId: String, fatId: String): Flow<List<FatPort>> = flow {
        val path = "users/$userId/fats/$fatId/ports"
        emitAll(
            db.collection("users").document(userId)
                .collection("fats").document(fatId)
                .collection("ports")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FatPort::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.portNumber }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeClients(userId: String): Flow<List<FiberClient>> =
        observeUserSubcollection(userId, "clients", FiberClient::class.java)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> =
        observeUserSubcollection(userId, "support_tickets", SupportTicket::class.java)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeReparaciones(userId: String): Flow<List<Reparacion>> =
        observeUserSubcollection(userId, "reparaciones", Reparacion::class.java)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeActivityLogs(userId: String): Flow<List<ActivityLog>> =
        observeUserSubcollection(userId, "activity_logs", ActivityLog::class.java)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    suspend fun ensureUserProfile(): Result<Unit> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Usuario no autenticado."))
        val uid = currentUser.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val isBootstrappedAdmin = currentUser.isEmailVerified &&
                currentUser.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true
            val isBootstrappedSupervisor = currentUser.isEmailVerified &&
                currentUser.email?.equals(BOOTSTRAPPED_SUPERVISOR_EMAIL, ignoreCase = true) == true
            if (!snap.exists()) {
                val initialRole = when {
                    isBootstrappedAdmin -> UserRole.ADMIN.name
                    isBootstrappedSupervisor -> UserRole.SUPERVISOR.name
                    else -> UserRole.TECNICO.name
                }
                val initialArea = if (isBootstrappedAdmin || isBootstrappedSupervisor) "TODAS" else NetworkArea.AREA_1.name
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to (currentUser.displayName?.take(100)?.ifBlank { "Técnico aba ultra" } ?: "Técnico aba ultra"),
                    "email" to (currentUser.email?.take(150) ?: ""),
                    "phone" to "",
                    "photoUrl" to (currentUser.photoUrl?.toString()?.take(500) ?: ""),
                    "avatarKey" to "default",
                    "role" to initialRole,
                    "assignedArea" to initialArea,
                    "biometricEnabled" to false,
                    "notificationsEnabled" to true,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                logActivityInternal(
                    uid = uid,
                    title = "Bienvenido a aba ultra",
                    message = "Tu cuenta está sincronizada en tiempo real con Firebase.",
                    category = LogCategory.SISTEMA,
                    area = "TODAS"
                )
            } else if (
                isBootstrappedSupervisor &&
                snap.getString("role") != UserRole.SUPERVISOR.name &&
                snap.getString("role") != UserRole.ADMIN.name
            ) {
                docRef.update(
                    mapOf(
                        "role" to UserRole.SUPERVISOR.name,
                        "assignedArea" to "TODAS",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                logActivityInternal(
                    uid = uid,
                    title = "Rol actualizado a Supervisor",
                    message = "Tu cuenta ahora tiene acceso a todos los menús de aba ultra.",
                    category = LogCategory.SISTEMA,
                    area = "TODAS"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(
        displayName: String,
        phone: String,
        avatarKey: String,
        assignedArea: String,
        biometricEnabled: Boolean,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(displayName.trim().length in 1..100) { "El nombre es obligatorio (máx. 100 caracteres)." }
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to displayName.trim(),
                    "phone" to phone.trim().take(30),
                    "avatarKey" to avatarKey.take(40),
                    "assignedArea" to assignedArea,
                    "biometricEnabled" to biometricEnabled,
                    "notificationsEnabled" to notificationsEnabled,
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

    // Supervisor/Admin-only role & status update
    suspend fun updateUserBySupervisor(
        targetUid: String,
        newRole: UserRole,
        assignedArea: String,
        active: Boolean
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            require(targetUid.isNotBlank()) { "UID inválido." }
            db.collection("users").document(targetUid).update(
                mapOf(
                    "role" to newRole.name,
                    "assignedArea" to assignedArea,
                    "active" to active,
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

    suspend fun saveCentral(central: FiberCentral): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/centrals"
        return try {
            val uid = requireUserId()
            require(central.code.trim().length in 2..40) { "El código debe tener entre 2 y 40 caracteres." }
            require(central.name.trim().length in 2..100) { "El nombre debe tener entre 2 y 100 caracteres." }
            require(central.capacityPorts in 1..100000) { "Capacidad inválida (1–100000)." }
            val col = db.collection("users").document(uid).collection("centrals")
            val isNew = central.id.isBlank()
            val docRef = if (isNew) col.document() else col.document(central.id)
            path = docRef.path
            val fields = mapOf(
                "code" to central.code.trim(),
                "name" to central.name.trim(),
                "area" to central.area,
                "address" to central.address.trim().ifBlank { "Sin dirección registrada" }.take(240),
                "latitude" to central.latitude.coerceIn(-90.0, 90.0),
                "longitude" to central.longitude.coerceIn(-180.0, 180.0),
                "capacityPorts" to central.capacityPorts,
                "status" to central.status,
                "notes" to central.notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                docRef.set(fields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
                logActivityInternal(uid, "Central registrada", "${central.code} · ${central.name} (${central.areaEnum.shortLabel})", LogCategory.NODO, central.area)
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (central.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOdn(odn: FiberOdn): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/odns"
        return try {
            val uid = requireUserId()
            require(odn.centralId.isNotBlank()) { "Debes seleccionar una Central para esta ODN." }
            require(odn.code.trim().length in 2..40) { "El código de la ODN debe tener entre 2 y 40 caracteres." }
            require(odn.name.trim().length in 2..100) { "El nombre de la ODN debe tener entre 2 y 100 caracteres." }
            require(odn.capacityFats in 1..1000) { "Capacidad de FATs inválida (1–1000)." }
            val col = db.collection("users").document(uid).collection("odns")
            val isNew = odn.id.isBlank()
            val docRef = if (isNew) col.document() else col.document(odn.id)
            path = docRef.path
            val fields = mapOf(
                "centralId" to odn.centralId.take(128),
                "centralCode" to odn.centralCode.ifBlank { "CEN" }.take(40),
                "code" to odn.code.trim().uppercase(),
                "name" to odn.name.trim(),
                "area" to odn.area,
                "splitterRatio" to odn.splitterRatio.ifBlank { "1:16" }.take(20),
                "capacityFats" to odn.capacityFats,
                "status" to odn.status,
                "latitude" to odn.latitude.coerceIn(-90.0, 90.0),
                "longitude" to odn.longitude.coerceIn(-180.0, 180.0),
                "notes" to odn.notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                docRef.set(fields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
                logActivityInternal(
                    uid,
                    "ODN registrada",
                    "${odn.code.uppercase()} · ${odn.name} (Central ${odn.centralCode})",
                    LogCategory.ODN,
                    odn.area
                )
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (odn.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOnu(onu: FiberOnu): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/onus"
        return try {
            val uid = requireUserId()
            require(onu.serialNumber.trim().length in 2..60) { "El serial de la ONU debe tener entre 2 y 60 caracteres." }
            require(onu.clientName.trim().isNotBlank()) { "El nombre del abonado/cliente es obligatorio." }
            val col = db.collection("users").document(uid).collection("onus")
            val isNew = onu.id.isBlank()
            val docRef = if (isNew) col.document() else col.document(onu.id)
            path = docRef.path
            val fields = mapOf(
                "serialNumber" to onu.serialNumber.trim().uppercase(),
                "model" to onu.model.trim().ifBlank { "ONU GPON" }.take(80),
                "fatId" to onu.fatId.take(128),
                "fatCode" to onu.fatCode.ifBlank { "SIN-FAT" }.take(40),
                "centralId" to onu.centralId.take(128),
                "clientName" to onu.clientName.trim().take(120),
                "area" to onu.area,
                "opticalPowerDbm" to onu.opticalPowerDbm.coerceIn(-60.0, 15.0),
                "latitude" to onu.latitude.coerceIn(-90.0, 90.0),
                "longitude" to onu.longitude.coerceIn(-180.0, 180.0),
                "status" to onu.status,
                "notes" to onu.notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                docRef.set(fields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
                logActivityInternal(uid, "ONU registrada", "${onu.serialNumber.uppercase()} · ${onu.clientName} (${onu.fatCode})", LogCategory.ONU, onu.area)
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (onu.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFat(fat: FatTerminal): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/fats"
        return try {
            val uid = requireUserId()
            require(fat.code.trim().length in 2..40) { "El código de la FAT debe tener entre 2 y 40 caracteres." }
            require(fat.name.trim().length in 2..100) { "El nombre de la FAT debe tener entre 2 y 100 caracteres." }
            require(fat.totalPorts in 1..128) { "Puertos totales debe estar entre 1 y 128." }
            val col = db.collection("users").document(uid).collection("fats")
            val isNew = fat.id.isBlank()
            val docRef = if (isNew) col.document() else col.document(fat.id)
            path = docRef.path

            val safeUsed = if (isNew) 0L else fat.usedPorts.coerceIn(0L, fat.totalPorts)
            val safeStatus = when {
                isNew -> FatStatus.ACTIVA.name
                safeUsed >= fat.totalPorts -> FatStatus.SATURADA.name
                safeUsed > 0L -> FatStatus.PARCIAL.name
                else -> FatStatus.ACTIVA.name
            }

            val fields = mapOf(
                "nodeId" to fat.nodeId.take(128),
                "nodeCode" to fat.nodeCode.ifBlank { fat.odnCode.ifBlank { "SIN-ODN" } }.take(40),
                "centralId" to fat.centralId.take(128),
                "odnId" to fat.odnId.take(128),
                "odnCode" to fat.odnCode.trim().take(40),
                "code" to fat.code.trim().uppercase(),
                "name" to fat.name.trim(),
                "area" to fat.area,
                "latitude" to fat.latitude.coerceIn(-90.0, 90.0),
                "longitude" to fat.longitude.coerceIn(-180.0, 180.0),
                "totalPorts" to fat.totalPorts,
                "usedPorts" to safeUsed,
                "opticalPowerDbm" to fat.opticalPowerDbm.coerceIn(-60.0, 15.0),
                "status" to safeStatus,
                "notes" to fat.notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isNew) {
                val batch = db.batch()
                batch.set(
                    docRef,
                    fields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())
                )
                // Initialize every assigned port with status LIBRE
                for (portNum in 1L..fat.totalPorts) {
                    val portRef = docRef.collection("ports").document("p_$portNum")
                    batch.set(
                        portRef,
                        mapOf(
                            "userId" to uid,
                            "fatId" to docRef.id,
                            "portNumber" to portNum,
                            "status" to PortStatus.LIBRE.name,
                            "clientName" to "",
                            "onuSerial" to "",
                            "notes" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                val odnLabel = if (fat.odnCode.isNotBlank()) "ODN ${fat.odnCode} · " else ""
                logActivityInternal(
                    uid,
                    "FAT registrada · ${fat.code.uppercase()}",
                    "${odnLabel}${fat.totalPorts} puertos inicializados en estado LIBRE.",
                    LogCategory.FAT,
                    fat.area
                )
            } else {
                // Ensure any missing ports (e.g., expanded totalPorts or legacy FAT) are created as LIBRE
                val existingPortsSnap = docRef.collection("ports").get().await()
                val existingPortNums = existingPortsSnap.documents.mapNotNull { it.getLong("portNumber") }.toSet()
                val batch = db.batch()
                batch.update(docRef, fields)
                for (portNum in 1L..fat.totalPorts) {
                    if (portNum !in existingPortNums) {
                        val portRef = docRef.collection("ports").document("p_$portNum")
                        batch.set(
                            portRef,
                            mapOf(
                                "userId" to uid,
                                "fatId" to docRef.id,
                                "portNumber" to portNum,
                                "status" to PortStatus.LIBRE.name,
                                "clientName" to "",
                                "onuSerial" to "",
                                "notes" to "",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (fat.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFatPort(fat: FatTerminal, port: FatPort): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/fats/${fat.id}/ports/${port.id}"
        return try {
            val uid = requireUserId()
            require(fat.id.isNotBlank()) { "FAT inválida." }
            val portDocId = port.id.ifBlank { "p_${port.portNumber}" }
            val fatRef = db.collection("users").document(uid).collection("fats").document(fat.id)
            val portRef = fatRef.collection("ports").document(portDocId)

            portRef.update(
                mapOf(
                    "status" to port.status,
                    "clientName" to port.clientName.trim().take(120),
                    "onuSerial" to port.onuSerial.trim().uppercase().take(60),
                    "notes" to port.notes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val allPortsSnap = fatRef.collection("ports").get().await()
            val occupiedCount = allPortsSnap.documents.count {
                it.getString("status") == PortStatus.OCUPADO.name
            }.toLong().coerceIn(0L, fat.totalPorts)
            val newFatStatus = when {
                occupiedCount >= fat.totalPorts -> FatStatus.SATURADA.name
                occupiedCount > 0L -> FatStatus.PARCIAL.name
                else -> FatStatus.ACTIVA.name
            }
            fatRef.update(
                mapOf(
                    "usedPorts" to occupiedCount,
                    "status" to newFatStatus,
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

    suspend fun deleteFatWithPorts(fatId: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/fats/$fatId"
        return try {
            val uid = requireUserId()
            val fatRef = db.collection("users").document(uid).collection("fats").document(fatId)
            val portsSnap = fatRef.collection("ports").get().await()
            val batch = db.batch()
            portsSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(fatRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSupportTicket(
        ticket: SupportTicket,
        previousTicket: SupportTicket? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/support_tickets"
        return try {
            val uid = requireUserId()
            require(ticket.ticketCode.trim().length in 2..40) { "El código de orden debe tener entre 2 y 40 caracteres." }
            require(ticket.title.trim().length in 2..120) { "El título debe tener entre 2 y 120 caracteres." }
            require(ticket.clientName.trim().length in 2..120) { "El cliente es obligatorio." }
            require(ticket.portNumber in 0L..128L) { "Número de puerto inválido (0–128)." }
            require(ticket.fatPowerDbm in -60.0..15.0) { "Potencia FAT dBm fuera de rango (-60 a 15)." }
            require(ticket.rosetaPowerDbm in -60.0..15.0) { "Potencia Roseta dBm fuera de rango (-60 a 15)." }
            require(ticket.dropMeters in 0.0..10000.0) { "Metros drop inválidos (0 a 10000)." }

            val col = db.collection("users").document(uid).collection("support_tickets")
            val isNew = ticket.id.isBlank()
            val docRef = if (isNew) col.document() else col.document(ticket.id)
            path = docRef.path
            val safeKind = if (ticket.type == SupportType.INSTALACION.name) {
                InstallationKind.fromRaw(ticket.installationType).name
            } else {
                ""
            }
            val fields = mapOf(
                "ticketCode" to ticket.ticketCode.trim().uppercase(),
                "type" to ticket.type,
                "title" to ticket.title.trim().take(120),
                "clientName" to ticket.clientName.trim().take(120),
                "contractNumber" to ticket.contractNumber.trim().take(60),
                "centralId" to ticket.centralId.trim().take(128),
                "centralCode" to ticket.centralCode.trim().take(40),
                "odnId" to ticket.odnId.trim().take(128),
                "odnCode" to ticket.odnCode.trim().take(40),
                "fatId" to ticket.fatId.trim().take(128),
                "fatCode" to ticket.fatCode.trim().take(40),
                "portNumber" to ticket.portNumber,
                "installationType" to safeKind,
                "clientIdNumber" to ticket.clientIdNumber.trim().take(30),
                "clientPhone" to ticket.clientPhone.trim().take(30),
                "visitDate" to ticket.visitDate.trim().take(20),
                "fatPowerDbm" to ticket.fatPowerDbm,
                "rosetaPowerDbm" to ticket.rosetaPowerDbm,
                "dropMeters" to ticket.dropMeters,
                "crew" to ticket.crew.trim().take(500),
                "sheetPhotoUri" to ticket.sheetPhotoUri.trim().take(500),
                "onuSerial" to ticket.onuSerial.trim().uppercase().take(60),
                "area" to ticket.area,
                "priority" to ticket.priority,
                "status" to ticket.status,
                "technicianName" to ticket.technicianName.trim().ifBlank { auth.currentUser?.displayName ?: "Técnico" }.take(100),
                "address" to ticket.address.trim().take(240),
                "latitude" to ticket.latitude.coerceIn(-90.0, 90.0),
                "longitude" to ticket.longitude.coerceIn(-180.0, 180.0),
                "notes" to ticket.notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                docRef.set(fields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(fields).await()
            }

            // Release previous FAT port if reassigned during an edit
            if (
                previousTicket != null &&
                previousTicket.type == SupportType.INSTALACION.name &&
                previousTicket.fatId.isNotBlank() &&
                previousTicket.portNumber > 0L &&
                (previousTicket.fatId != ticket.fatId || previousTicket.portNumber != ticket.portNumber)
            ) {
                releaseOrUpdateFatPortInternal(
                    uid = uid,
                    fatId = previousTicket.fatId,
                    portNumber = previousTicket.portNumber,
                    status = PortStatus.LIBRE.name,
                    clientName = "",
                    notes = ""
                )
            }

            // Mark selected FAT port as OCUPADO when saving an installation
            if (
                ticket.type == SupportType.INSTALACION.name &&
                ticket.fatId.isNotBlank() &&
                ticket.portNumber > 0L
            ) {
                val noteDetail = "Instalación ${ticket.ticketCode.trim().uppercase()} (${InstallationKind.fromRaw(safeKind).label})"
                releaseOrUpdateFatPortInternal(
                    uid = uid,
                    fatId = ticket.fatId,
                    portNumber = ticket.portNumber,
                    status = PortStatus.OCUPADO.name,
                    clientName = ticket.clientName.trim().take(120),
                    notes = noteDetail
                )
            }

            if (isNew) {
                val cat = if (ticket.type == SupportType.INSTALACION.name) LogCategory.INSTALACION else LogCategory.REPARACION
                val portInfo = if (ticket.portNumber > 0L) " · Puerto #${ticket.portNumber} OCUPADO" else ""
                logActivityInternal(
                    uid,
                    "${ticket.typeEnum.label} · ${ticket.ticketCode.uppercase()}",
                    "${ticket.clientName} — ${ticket.title}${portInfo} (${ticket.statusEnum.label})",
                    cat,
                    ticket.area
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (ticket.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveReparacion(repair: Reparacion): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reparaciones"
        return try {
            val uid = requireUserId()
            val cleanReportId = repair.reportId.trim()
            require(cleanReportId.length in 1..60) { "Ingresa un número ID de reporte válido (1–60 caracteres)." }
            require(repair.clientName.trim().length in 2..120) { "El nombre del cliente es obligatorio." }
            require(repair.repairDate.trim().isNotBlank()) { "Selecciona la fecha de reparación." }
            require(repair.portNumber in 0L..128L) { "Número de puerto inválido (0–128)." }
            require(repair.fatPowerDbm in -60.0..15.0) { "Potencia FAT dBm fuera de rango (-60 a 15)." }
            require(repair.rosetaPowerDbm in -60.0..15.0) { "Potencia Roseta dBm fuera de rango (-60 a 15)." }
            require(repair.dropMeters in 0.0..10000.0) { "Metros drop inválidos (0 a 10000)." }

            val col = db.collection("users").document(uid).collection("reparaciones")
            val isNew = repair.id.isBlank()
            val safeDocId = cleanReportId
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "-")
                .trim('-')
                .take(120)
            val docRef = if (isNew) {
                if (safeDocId.isNotBlank()) col.document(safeDocId) else col.document()
            } else {
                col.document(repair.id)
            }
            path = docRef.path

            if (isNew && docRef.get().await().exists()) {
                return Result.failure(IllegalStateException("Ya existe una reparación registrada con el ID de reporte $cleanReportId."))
            }

            val safeKind = InstallationKind.fromRaw(repair.installationType).name
            val fields = mapOf(
                "reportId" to cleanReportId,
                "sourceInstallationId" to repair.sourceInstallationId.trim().take(128),
                "clientName" to repair.clientName.trim().take(120),
                "clientIdNumber" to repair.clientIdNumber.trim().take(30),
                "clientPhone" to repair.clientPhone.trim().take(30),
                "centralId" to repair.centralId.trim().take(128),
                "centralCode" to repair.centralCode.trim().take(40),
                "odnId" to repair.odnId.trim().take(128),
                "odnCode" to repair.odnCode.trim().take(40),
                "fatId" to repair.fatId.trim().take(128),
                "fatCode" to repair.fatCode.trim().take(40),
                "portNumber" to repair.portNumber,
                "installationType" to safeKind,
                "visitDate" to repair.visitDate.trim().take(20),
                "fatPowerDbm" to repair.fatPowerDbm,
                "rosetaPowerDbm" to repair.rosetaPowerDbm,
                "dropMeters" to repair.dropMeters,
                "crew" to repair.crew.trim().take(500),
                "sheetPhotoUri" to repair.sheetPhotoUri.trim().take(500),
                "area" to repair.area,
                "status" to repair.status,
                "technicianName" to repair.technicianName.trim().ifBlank { auth.currentUser?.displayName ?: "Técnico" }.take(100),
                "address" to repair.address.trim().take(240),
                "latitude" to repair.latitude.coerceIn(-90.0, 90.0),
                "longitude" to repair.longitude.coerceIn(-180.0, 180.0),
                "repairDate" to repair.repairDate.trim().take(20),
                "repairComments" to repair.repairComments.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            // Always writes exclusively to `reparaciones` without modifying original installation records
            if (isNew) {
                docRef.set(fields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
                logActivityInternal(
                    uid,
                    "Reparación · Reporte $cleanReportId",
                    "${repair.clientName.trim()} — Fecha ${repair.repairDate.trim()} (${repair.statusEnum.label})",
                    LogCategory.REPARACION,
                    repair.area
                )
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (repair.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun releaseOrUpdateFatPortInternal(
        uid: String,
        fatId: String,
        portNumber: Long,
        status: String,
        clientName: String,
        notes: String
    ) {
        val fatRef = db.collection("users").document(uid).collection("fats").document(fatId)
        val fatSnap = fatRef.get().await()
        if (!fatSnap.exists()) return
        val totalPorts = (fatSnap.getLong("totalPorts") ?: 128L).coerceIn(1L, 128L)
        val portRef = fatRef.collection("ports").document("p_$portNumber")
        val portSnap = portRef.get().await()
        if (portSnap.exists()) {
            portRef.update(
                mapOf(
                    "status" to status,
                    "clientName" to clientName,
                    "notes" to notes.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            portRef.set(
                mapOf(
                    "userId" to uid,
                    "fatId" to fatId,
                    "portNumber" to portNumber,
                    "status" to status,
                    "clientName" to clientName,
                    "onuSerial" to "",
                    "notes" to notes.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        val allPortsSnap = fatRef.collection("ports").get().await()
        val occupiedCount = allPortsSnap.documents.count {
            it.getString("status") == PortStatus.OCUPADO.name
        }.toLong().coerceIn(0L, totalPorts)
        val newFatStatus = when {
            occupiedCount >= totalPorts -> FatStatus.SATURADA.name
            occupiedCount > 0L -> FatStatus.PARCIAL.name
            else -> FatStatus.ACTIVA.name
        }
        fatRef.update(
            mapOf(
                "usedPorts" to occupiedCount,
                "status" to newFatStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteDocument(collectionName: String, docId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collectionName/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "ID inválido." }
            val docRef = db.collection("users").document(uid).collection(collectionName).document(docId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markLogRead(logId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/activity_logs/$logId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("activity_logs").document(logId)
            path = docRef.path
            docRef.update(mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logActivity(
        title: String,
        message: String,
        category: LogCategory,
        area: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            logActivityInternal(uid, title, message, category, area)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/activity_logs")
            Result.failure(e)
        }
    }

    private suspend fun logActivityInternal(
        uid: String,
        title: String,
        message: String,
        category: LogCategory,
        area: String
    ) {
        val docRef = db.collection("users").document(uid).collection("activity_logs").document()
        docRef.set(
            mapOf(
                "userId" to uid,
                "title" to title.take(120),
                "message" to message.take(500),
                "category" to category.name,
                "area" to area,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
