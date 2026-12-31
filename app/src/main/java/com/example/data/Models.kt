package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    ADMIN_DINAS("Dinas Pendidikan"),
    SCHOOL_OPERATOR("Operator Sekolah");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: SCHOOL_OPERATOR
    }
}

enum class SchoolCategory(val label: String, val shortLabel: String) {
    SD_NEGERI("SD Negeri", "SDN"),
    SD_SWASTA("SD Swasta", "SDS"),
    SMP_NEGERI("SMP Negeri", "SMPN"),
    SMP_SWASTA("SMP Swasta", "SMPS");

    companion object {
        fun fromRaw(raw: String?): SchoolCategory =
            entries.firstOrNull { it.name == raw } ?: SD_NEGERI

        fun fromLabelOrName(raw: String?): SchoolCategory {
            val normalized = raw?.trim()?.uppercase().orEmpty()
            return when {
                normalized.contains("SMP") && normalized.contains("SWASTA") -> SMP_SWASTA
                normalized.contains("SMP") && (normalized.contains("NEGERI") || normalized.contains("SMPN")) -> SMP_NEGERI
                normalized.contains("SMPS") -> SMP_SWASTA
                normalized.contains("SD") && normalized.contains("SWASTA") -> SD_SWASTA
                normalized.contains("SDS") -> SD_SWASTA
                else -> entries.firstOrNull { it.name == normalized } ?: SD_NEGERI
            }
        }
    }
}

enum class AtsStatus(val label: String, val shortLabel: String) {
    DROP_OUT("Putus Sekolah", "DO"),
    NEVER_ENROLLED("Belum Pernah Sekolah", "BPS"),
    NOT_CONTINUING("Lulus Tidak Melanjutkan", "LTM"),
    RETURNED_TO_SCHOOL("Kembali Bersekolah", "Aktif");

    companion object {
        fun fromRaw(raw: String?): AtsStatus =
            entries.firstOrNull { it.name == raw } ?: DROP_OUT

        fun fromLabelOrName(raw: String?): AtsStatus {
            val normalized = raw?.trim()?.lowercase().orEmpty()
            return when {
                normalized.contains("belum") || normalized == "bps" || normalized == "never_enrolled" -> NEVER_ENROLLED
                normalized.contains("tidak lanjut") || normalized.contains("melanjutkan") || normalized == "ltm" || normalized == "not_continuing" -> NOT_CONTINUING
                normalized.contains("kembali") || normalized.contains("aktif") || normalized == "returned_to_school" -> RETURNED_TO_SCHOOL
                else -> entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: DROP_OUT
            }
        }
    }
}

enum class VerificationStatus(val label: String) {
    PENDING("Menunggu Verifikasi"),
    VERIFIED("Terverifikasi"),
    REVISION_NEEDED("Perlu Perbaikan");

    companion object {
        fun fromRaw(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AuditAction(val label: String) {
    CREATE("Tambah Data"),
    UPDATE("Ubah Data"),
    DELETE("Hapus Data"),
    VERIFY("Verifikasi Dinas"),
    REVISION("Catatan Perbaikan"),
    IMPORT("Impor Excel"),
    ARCHIVE("Arsip Semester"),
    BACKUP("Cadangan Data"),
    REGISTER("Registrasi Akun"),
    RESTORE("Pulihkan Cadangan");

    companion object {
        fun fromRaw(raw: String?): AuditAction =
            entries.firstOrNull { it.name == raw } ?: UPDATE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.SCHOOL_OPERATOR.name,
    val schoolName: String = "",
    val schoolNpsn: String = "",
    val schoolCategory: String = SchoolCategory.SD_NEGERI.name,
    val kecamatan: String = PasuruanRegions.kecamatanList.first(),
    val kelurahan: String = PasuruanRegions.kelurahanFor(PasuruanRegions.kecamatanList.first()).first(),
    val phone: String? = null,
    val registered: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: UserRole get() = UserRole.fromRaw(role)
    val isAdminDinas: Boolean get() = roleEnum == UserRole.ADMIN_DINAS
    val categoryLabel: String
        get() = if (schoolCategory == "DINAS") "Dinas Pendidikan" else SchoolCategory.fromRaw(schoolCategory).label

    fun toCreateMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any?>(
            "uid" to uid,
            "email" to email.trim(),
            "displayName" to displayName.trim().take(120),
            "role" to role,
            "schoolName" to schoolName.trim().take(120),
            "schoolNpsn" to schoolNpsn.trim().take(20),
            "schoolCategory" to schoolCategory,
            "kecamatan" to kecamatan,
            "kelurahan" to kelurahan,
            "phone" to phone?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
            "registered" to registered,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return base.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class AtsRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val schoolName: String = "",
    val schoolNpsn: String = "",
    val schoolCategory: String = SchoolCategory.SD_NEGERI.name,
    val studentName: String = "",
    val studentNameLower: String = "",
    val nisn: String = "",
    val gender: String = "L",
    val birthDate: String = "",
    val parentName: String = "",
    val address: String = "",
    val kecamatan: String = PasuruanRegions.kecamatanList.first(),
    val kelurahan: String = PasuruanRegions.kelurahanFor(PasuruanRegions.kecamatanList.first()).first(),
    val atsStatus: String = AtsStatus.DROP_OUT.name,
    val lastGrade: String = "",
    val reason: String = PasuruanRegions.atsReasons.first(),
    val semester: String = PasuruanRegions.currentDefaultSemester,
    val verificationStatus: String = VerificationStatus.PENDING.name,
    val verificationNote: String? = null,
    val verifiedByUid: String? = null,
    val verifiedByEmail: String? = null,
    val verifiedAt: Timestamp? = null,
    val notes: String? = null,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: SchoolCategory get() = SchoolCategory.fromRaw(schoolCategory)
    val atsStatusEnum: AtsStatus get() = AtsStatus.fromRaw(atsStatus)
    val verificationEnum: VerificationStatus get() = VerificationStatus.fromRaw(verificationStatus)

    fun maskedNisn(maskEnabled: Boolean): String {
        if (!maskEnabled || nisn.length < 6) return nisn
        return nisn.take(2) + "*".repeat((nisn.length - 4).coerceAtLeast(2)) + nisn.takeLast(2)
    }

    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val cleanName = studentName.trim().take(120)
        val base = mutableMapOf<String, Any?>(
            "ownerUid" to ownerUid,
            "schoolName" to schoolName.trim().take(120),
            "schoolNpsn" to schoolNpsn.trim().take(20),
            "schoolCategory" to SchoolCategory.fromRaw(schoolCategory).name,
            "studentName" to cleanName,
            "studentNameLower" to cleanName.lowercase(),
            "nisn" to nisn.trim().take(20),
            "gender" to if (gender == "P") "P" else "L",
            "birthDate" to birthDate.trim().take(20),
            "parentName" to parentName.trim().take(120),
            "address" to address.trim().take(240),
            "kecamatan" to kecamatan,
            "kelurahan" to kelurahan.trim().take(60),
            "atsStatus" to AtsStatus.fromRaw(atsStatus).name,
            "lastGrade" to lastGrade.trim().take(40),
            "reason" to reason.trim().take(80),
            "semester" to semester.trim().take(30),
            "verificationStatus" to VerificationStatus.PENDING.name,
            "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
            "archived" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return base.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(resubmitPending: Boolean): Map<String, Any> {
        val cleanName = studentName.trim().take(120)
        val base = mutableMapOf<String, Any?>(
            "schoolName" to schoolName.trim().take(120),
            "schoolNpsn" to schoolNpsn.trim().take(20),
            "schoolCategory" to SchoolCategory.fromRaw(schoolCategory).name,
            "studentName" to cleanName,
            "studentNameLower" to cleanName.lowercase(),
            "nisn" to nisn.trim().take(20),
            "gender" to if (gender == "P") "P" else "L",
            "birthDate" to birthDate.trim().take(20),
            "parentName" to parentName.trim().take(120),
            "address" to address.trim().take(240),
            "kecamatan" to kecamatan,
            "kelurahan" to kelurahan.trim().take(60),
            "atsStatus" to AtsStatus.fromRaw(atsStatus).name,
            "lastGrade" to lastGrade.trim().take(40),
            "reason" to reason.trim().take(80),
            "semester" to semester.trim().take(30),
            "verificationStatus" to if (resubmitPending) VerificationStatus.PENDING.name else VerificationStatus.fromRaw(verificationStatus).name,
            "notes" to (notes?.trim()?.take(500) ?: ""),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return base.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class SemesterArchive(
    @DocumentId val id: String = "",
    val semester: String = "",
    val ownerUid: String = "",
    val totalAts: Long = 0L,
    val dropOutCount: Long = 0L,
    val neverEnrolledCount: Long = 0L,
    val notContinuingCount: Long = 0L,
    val returnedCount: Long = 0L,
    val verifiedCount: Long = 0L,
    val pendingCount: Long = 0L,
    val sdNegeriCount: Long = 0L,
    val sdSwastaCount: Long = 0L,
    val smpNegeriCount: Long = 0L,
    val smpSwastaCount: Long = 0L,
    val bugulKidulCount: Long = 0L,
    val gadingrejoCount: Long = 0L,
    val panggungrejoCount: Long = 0L,
    val purworejoCount: Long = 0L,
    val locked: Boolean = false,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val actorRole: String = UserRole.SCHOOL_OPERATOR.name,
    val action: String = AuditAction.UPDATE.name,
    val targetType: String = "ats_records",
    val targetId: String = "",
    val summary: String = "",
    val schoolName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val actionEnum: AuditAction get() = AuditAction.fromRaw(action)
}

@Keep
@IgnoreExtraProperties
data class BackupRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val createdByEmail: String = "",
    val label: String = "",
    val semester: String = "",
    val recordCount: Long = 0L,
    val format: String = "CLOUD_METADATA",
    val checksum: String = "",
    val scope: String = "SCHOOL_ONLY",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ImportedStudentDraft(
    val rowNumber: Int,
    val studentName: String,
    val nisn: String,
    val gender: String,
    val birthDate: String,
    val parentName: String,
    val address: String,
    val schoolName: String,
    val schoolNpsn: String,
    val schoolCategory: SchoolCategory,
    val kecamatan: String,
    val kelurahan: String,
    val atsStatus: AtsStatus,
    val lastGrade: String,
    val reason: String,
    val semester: String,
    val notes: String,
    val validationError: String? = null
) {
    val isValid: Boolean get() = validationError == null
}

data class SemesterTrendPoint(
    val semester: String,
    val shortLabel: String,
    val total: Int,
    val returned: Int,
    val verified: Int,
    val isArchivedSnapshot: Boolean
)

data class FilterState(
    val searchQuery: String = "",
    val semester: String = "SEMUA",
    val schoolCategory: SchoolCategory? = null,
    val kecamatan: String? = null,
    val kelurahan: String? = null,
    val atsStatus: AtsStatus? = null,
    val verificationStatus: VerificationStatus? = null
) {
    val activeFilterCount: Int
        get() = listOfNotNull(
            schoolCategory,
            kecamatan,
            kelurahan,
            atsStatus,
            verificationStatus
        ).size + if (semester != "SEMUA") 1 else 0
}
