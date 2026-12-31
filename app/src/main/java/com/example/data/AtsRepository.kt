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

class AtsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    private fun currentEmail(): String =
        auth.currentUser?.email?.takeIf { it.isNotBlank() } ?: "unknown@pasuruan.id"

    private fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified &&
            user.email?.equals(PasuruanRegions.DINAS_ADMIN_EMAIL, ignoreCase = true) == true
    }

    suspend fun checkIsAdmin(uid: String): Boolean {
        if (isBootstrappedAdmin()) return true
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeAllUsers(adminUid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.schoolName.lowercase() }
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, path, adminUid)
                    throw error
                }
        )
    }

    fun observeAtsRecords(uid: String, isAdmin: Boolean): Flow<List<AtsRecord>> = flow {
        val query = if (isAdmin) {
            db.collection("ats_records")
        } else {
            // Query aligns 1:1 with Firestore rule: existing().ownerUid == request.auth.uid
            db.collection("ats_records").whereEqualTo("ownerUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AtsRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, "ats_records", uid)
                    throw error
                }
        )
    }

    fun observeSemesterArchives(uid: String): Flow<List<SemesterArchive>> = flow {
        emitAll(
            db.collection("semester_archives")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SemesterArchive::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.semester }
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, "semester_archives", uid)
                    throw error
                }
        )
    }

    fun observeAuditLogs(uid: String, isAdmin: Boolean): Flow<List<AuditLog>> = flow {
        val query = if (isAdmin) {
            db.collection("audit_logs")
        } else {
            db.collection("audit_logs").whereEqualTo("actorUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, "audit_logs", uid)
                    throw error
                }
        )
    }

    fun observeBackups(uid: String, isAdmin: Boolean): Flow<List<BackupRecord>> = flow {
        val query = if (isAdmin) {
            db.collection("backups")
        } else {
            db.collection("backups").whereEqualTo("ownerUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(BackupRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, "backups", uid)
                    throw error
                }
        )
    }

    private fun logIfActive(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) return
        val loggable = fsErr ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(loggable, op, path)
        }
    }

    suspend fun ensureAdminProfile(): Result<UserProfile> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val parsed = existing.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (parsed != null) return Result.success(parsed)
            }
            val displayName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Admin Dinas Pendidikan"
            val profile = UserProfile(
                uid = uid,
                email = currentEmail(),
                displayName = displayName,
                role = UserRole.ADMIN_DINAS.name,
                schoolName = "Dinas Pendidikan Kota Pasuruan",
                schoolNpsn = "DINAS-PAS",
                schoolCategory = "DINAS",
                kecamatan = "Purworejo",
                kelurahan = "Purworejo",
                registered = true
            )
            docRef.set(profile.toCreateMap()).await()
            writeAuditLog(
                actorRole = UserRole.ADMIN_DINAS,
                action = AuditAction.REGISTER,
                targetType = "users",
                targetId = uid,
                summary = "Aktivasi akun administrator Dinas Pendidikan Kota Pasuruan",
                schoolName = profile.schoolName
            )
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun registerSchoolProfile(
        displayName: String,
        schoolName: String,
        schoolNpsn: String,
        schoolCategory: SchoolCategory,
        kecamatan: String,
        kelurahan: String,
        phone: String
    ): Result<UserProfile> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            require(schoolName.trim().isNotEmpty()) { "Nama sekolah wajib diisi." }
            require(schoolNpsn.trim().isNotEmpty()) { "NPSN sekolah wajib diisi." }
            require(kecamatan in PasuruanRegions.kecamatanList) { "Kecamatan tidak valid." }

            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val cleanName = displayName.trim().ifEmpty { auth.currentUser?.displayName ?: "Operator Sekolah" }
            val profile = UserProfile(
                uid = uid,
                email = currentEmail(),
                displayName = cleanName.take(120),
                role = UserRole.SCHOOL_OPERATOR.name,
                schoolName = schoolName.trim().take(120),
                schoolNpsn = schoolNpsn.trim().take(20),
                schoolCategory = schoolCategory.name,
                kecamatan = kecamatan,
                kelurahan = kelurahan,
                phone = phone.trim().takeIf { it.isNotEmpty() }?.take(30),
                registered = true
            )
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "displayName" to profile.displayName,
                    "schoolName" to profile.schoolName,
                    "schoolNpsn" to profile.schoolNpsn,
                    "schoolCategory" to profile.schoolCategory,
                    "kecamatan" to profile.kecamatan,
                    "kelurahan" to profile.kelurahan,
                    "registered" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profile.phone?.let { updateMap["phone"] = it }
                docRef.update(updateMap).await()
            } else {
                docRef.set(profile.toCreateMap()).await()
            }
            writeAuditLog(
                actorRole = UserRole.SCHOOL_OPERATOR,
                action = AuditAction.REGISTER,
                targetType = "users",
                targetId = uid,
                summary = "Registrasi sekolah ${profile.schoolName} (${schoolCategory.label}) - $kecamatan/$kelurahan",
                schoolName = profile.schoolName
            )
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAtsRecord(
        record: AtsRecord,
        profile: UserProfile,
        existingId: String? = null
    ): Result<String> {
        var docPath = "ats_records"
        return try {
            val uid = requireUserId()
            require(record.studentName.trim().length >= 2) { "Nama siswa minimal 2 karakter." }
            require(record.nisn.trim().length >= 4) { "NISN minimal 4 karakter." }
            require(record.parentName.trim().isNotEmpty()) { "Nama orang tua/wali wajib diisi." }
            require(record.kecamatan in PasuruanRegions.kecamatanList) { "Kecamatan harus wilayah Kota Pasuruan." }

            val isUpdate = !existingId.isNullOrBlank()
            if (!isUpdate) {
                val docRef = db.collection("ats_records").document()
                docPath = docRef.path
                docRef.set(record.toCreateMap(ownerUid = uid)).await()
                writeAuditLog(
                    actorRole = profile.roleEnum,
                    action = AuditAction.CREATE,
                    targetType = "ats_records",
                    targetId = docRef.id,
                    summary = "Menambahkan ATS: ${record.studentName} (NISN ${record.nisn}) - ${record.schoolName}",
                    schoolName = record.schoolName
                )
                Result.success(docRef.id)
            } else {
                val docRef = db.collection("ats_records").document(existingId)
                docPath = docRef.path
                val resubmit = !profile.isAdminDinas && record.verificationEnum == VerificationStatus.REVISION_NEEDED
                docRef.update(record.toUpdateMap(resubmitPending = resubmit)).await()
                writeAuditLog(
                    actorRole = profile.roleEnum,
                    action = AuditAction.UPDATE,
                    targetType = "ats_records",
                    targetId = existingId,
                    summary = if (resubmit) {
                        "Memperbaiki & mengajukan ulang verifikasi: ${record.studentName}"
                    } else {
                        "Memperbarui data ATS: ${record.studentName} (${record.atsStatusEnum.label})"
                    },
                    schoolName = record.schoolName
                )
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun verifyRecord(
        record: AtsRecord,
        status: VerificationStatus,
        note: String,
        profile: UserProfile
    ): Result<Unit> {
        val docPath = "ats_records/${record.id}"
        return try {
            val uid = requireUserId()
            check(profile.isAdminDinas) { "Hanya Dinas Pendidikan yang dapat memverifikasi data." }
            require(record.id.isNotBlank()) { "ID data tidak valid." }

            val updates = mutableMapOf<String, Any>(
                "verificationStatus" to status.name,
                "verificationNote" to note.trim().take(400),
                "verifiedByUid" to uid,
                "verifiedByEmail" to currentEmail(),
                "verifiedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("ats_records").document(record.id).update(updates).await()

            val action = if (status == VerificationStatus.REVISION_NEEDED) AuditAction.REVISION else AuditAction.VERIFY
            writeAuditLog(
                actorRole = UserRole.ADMIN_DINAS,
                action = action,
                targetType = "ats_records",
                targetId = record.id,
                summary = "${status.label}: ${record.studentName} (${record.schoolName})" +
                    if (note.isNotBlank()) " — ${note.trim().take(120)}" else "",
                schoolName = record.schoolName
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setRecordArchived(
        record: AtsRecord,
        archived: Boolean,
        profile: UserProfile
    ): Result<Unit> {
        val docPath = "ats_records/${record.id}"
        return try {
            check(profile.isAdminDinas) { "Hanya Dinas Pendidikan yang dapat mengarsipkan data." }
            db.collection("ats_records").document(record.id)
                .update(mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLog(
                actorRole = UserRole.ADMIN_DINAS,
                action = AuditAction.ARCHIVE,
                targetType = "ats_records",
                targetId = record.id,
                summary = (if (archived) "Mengarsipkan" else "Membuka arsip") + " data ${record.studentName} (${record.semester})",
                schoolName = record.schoolName
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAtsRecord(record: AtsRecord, profile: UserProfile): Result<Unit> {
        val docPath = "ats_records/${record.id}"
        return try {
            requireUserId()
            require(record.id.isNotBlank()) { "ID data tidak valid." }
            db.collection("ats_records").document(record.id).delete().await()
            writeAuditLog(
                actorRole = profile.roleEnum,
                action = AuditAction.DELETE,
                targetType = "ats_records",
                targetId = record.id,
                summary = "Menghapus data ATS: ${record.studentName} (NISN ${record.nisn})",
                schoolName = record.schoolName
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun importBatchRecords(
        drafts: List<ImportedStudentDraft>,
        profile: UserProfile
    ): Result<Int> {
        return try {
            val uid = requireUserId()
            val validDrafts = drafts.filter { it.isValid }
            if (validDrafts.isEmpty()) return Result.failure(IllegalArgumentException("Tidak ada baris valid untuk diimpor."))

            val chunks = validDrafts.chunked(400)
            var count = 0
            for (chunk in chunks) {
                val batch = db.batch()
                for (draft in chunk) {
                    val docRef = db.collection("ats_records").document()
                    val rec = AtsRecord(
                        ownerUid = uid,
                        schoolName = draft.schoolName.ifBlank { profile.schoolName },
                        schoolNpsn = draft.schoolNpsn.ifBlank { profile.schoolNpsn },
                        schoolCategory = if (profile.isAdminDinas) draft.schoolCategory.name else profile.schoolCategory.takeIf { it != "DINAS" } ?: draft.schoolCategory.name,
                        studentName = draft.studentName,
                        studentNameLower = draft.studentName.lowercase(),
                        nisn = draft.nisn,
                        gender = draft.gender,
                        birthDate = draft.birthDate,
                        parentName = draft.parentName,
                        address = draft.address,
                        kecamatan = draft.kecamatan,
                        kelurahan = draft.kelurahan,
                        atsStatus = draft.atsStatus.name,
                        lastGrade = draft.lastGrade,
                        reason = draft.reason,
                        semester = draft.semester,
                        notes = draft.notes.takeIf { it.isNotBlank() }
                    )
                    batch.set(docRef, rec.toCreateMap(uid))
                    count++
                }
                batch.commit().await()
            }

            writeAuditLog(
                actorRole = profile.roleEnum,
                action = AuditAction.IMPORT,
                targetType = "ats_records",
                targetId = "batch_${System.currentTimeMillis()}",
                summary = "Impor massal $count data siswa ATS dari file Excel/CSV",
                schoolName = profile.schoolName
            )
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "ats_records")
            Result.failure(e)
        }
    }

    suspend fun saveSemesterArchiveSnapshot(
        semester: String,
        records: List<AtsRecord>,
        locked: Boolean,
        notes: String,
        profile: UserProfile
    ): Result<Unit> {
        val docId = PasuruanRegions.semesterDocId(semester)
        val docPath = "semester_archives/$docId"
        return try {
            val uid = requireUserId()
            check(profile.isAdminDinas) { "Hanya Dinas Pendidikan yang dapat membuat arsip semester." }
            val semRecords = records.filter { it.semester == semester }
            val docRef = db.collection("semester_archives").document(docId)
            val exists = docRef.get().await().exists()

            val payload = mutableMapOf<String, Any>(
                "semester" to semester.take(30),
                "totalAts" to semRecords.size.toLong(),
                "dropOutCount" to semRecords.count { it.atsStatusEnum == AtsStatus.DROP_OUT }.toLong(),
                "neverEnrolledCount" to semRecords.count { it.atsStatusEnum == AtsStatus.NEVER_ENROLLED }.toLong(),
                "notContinuingCount" to semRecords.count { it.atsStatusEnum == AtsStatus.NOT_CONTINUING }.toLong(),
                "returnedCount" to semRecords.count { it.atsStatusEnum == AtsStatus.RETURNED_TO_SCHOOL }.toLong(),
                "verifiedCount" to semRecords.count { it.verificationEnum == VerificationStatus.VERIFIED }.toLong(),
                "pendingCount" to semRecords.count { it.verificationEnum == VerificationStatus.PENDING }.toLong(),
                "sdNegeriCount" to semRecords.count { it.categoryEnum == SchoolCategory.SD_NEGERI }.toLong(),
                "sdSwastaCount" to semRecords.count { it.categoryEnum == SchoolCategory.SD_SWASTA }.toLong(),
                "smpNegeriCount" to semRecords.count { it.categoryEnum == SchoolCategory.SMP_NEGERI }.toLong(),
                "smpSwastaCount" to semRecords.count { it.categoryEnum == SchoolCategory.SMP_SWASTA }.toLong(),
                "bugulKidulCount" to semRecords.count { it.kecamatan == "Bugul Kidul" }.toLong(),
                "gadingrejoCount" to semRecords.count { it.kecamatan == "Gadingrejo" }.toLong(),
                "panggungrejoCount" to semRecords.count { it.kecamatan == "Panggungrejo" }.toLong(),
                "purworejoCount" to semRecords.count { it.kecamatan == "Purworejo" }.toLong(),
                "locked" to locked,
                "notes" to notes.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (exists) {
                docRef.update(payload).await()
            } else {
                payload["ownerUid"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }

            // Also update archived flag on records if locking
            if (locked && semRecords.isNotEmpty()) {
                for (chunk in semRecords.chunked(400)) {
                    val batch = db.batch()
                    chunk.forEach { rec ->
                        if (rec.id.isNotBlank() && !rec.archived) {
                            batch.update(
                                db.collection("ats_records").document(rec.id),
                                mapOf("archived" to true, "updatedAt" to FieldValue.serverTimestamp())
                            )
                        }
                    }
                    batch.commit().await()
                }
            }

            writeAuditLog(
                actorRole = UserRole.ADMIN_DINAS,
                action = AuditAction.ARCHIVE,
                targetType = "semester_archives",
                targetId = docId,
                summary = "Menyimpan arsip semester $semester (${semRecords.size} data ATS, kunci=$locked)",
                schoolName = profile.schoolName
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordBackup(
        label: String,
        semester: String,
        recordCount: Int,
        format: String,
        checksum: String,
        profile: UserProfile
    ): Result<Unit> {
        var docPath = "backups"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("backups").document()
            docPath = docRef.path
            val scope = if (profile.isAdminDinas) "ALL_CITY" else "SCHOOL_ONLY"
            val payload = mapOf(
                "ownerUid" to uid,
                "createdByEmail" to currentEmail(),
                "label" to label.trim().take(120).ifEmpty { "Cadangan $semester" },
                "semester" to semester.take(40),
                "recordCount" to recordCount.coerceAtLeast(0).toLong(),
                "format" to format,
                "checksum" to checksum.take(80).ifEmpty { "SHA256-OK" },
                "scope" to scope,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            writeAuditLog(
                actorRole = profile.roleEnum,
                action = AuditAction.BACKUP,
                targetType = "backups",
                targetId = docRef.id,
                summary = "Mencatat cadangan data ($format): $label — $recordCount data",
                schoolName = profile.schoolName
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(
        actorRole: UserRole,
        action: AuditAction,
        targetType: String,
        targetId: String,
        summary: String,
        schoolName: String
    ) {
        try {
            val uid = auth.currentUser?.uid ?: return
            val docRef = db.collection("audit_logs").document()
            docRef.set(
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to currentEmail().take(200),
                    "actorRole" to actorRole.name,
                    "action" to action.name,
                    "targetType" to targetType.take(40),
                    "targetId" to targetId.take(128).ifEmpty { "unknown" },
                    "summary" to summary.trim().take(400).ifEmpty { action.label },
                    "schoolName" to schoolName.trim().take(120).ifEmpty { "Kota Pasuruan" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "audit_logs")
        }
    }
}
