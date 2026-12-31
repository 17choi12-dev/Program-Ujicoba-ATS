package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AtsRecord
import com.example.data.AtsRepository
import com.example.data.AtsStatus
import com.example.data.AuditLog
import com.example.data.BackupRecord
import com.example.data.FilterState
import com.example.data.ImportedStudentDraft
import com.example.data.PasuruanRegions
import com.example.data.PreferencesStore
import com.example.data.SchoolCategory
import com.example.data.SemesterArchive
import com.example.data.SemesterTrendPoint
import com.example.data.UserProfile
import com.example.data.VerificationStatus
import com.example.data.friendlyFirestoreMessage
import com.example.util.ExcelPdfExportHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface SessionState {
    data object Loading : SessionState
    data object NeedsSchoolRegistration : SessionState
    data class Ready(val profile: UserProfile) : SessionState
    data class Error(val message: String) : SessionState
}

sealed interface DataLoadState<out T> {
    data object Loading : DataLoadState<Nothing>
    data class Success<T>(val data: T) : DataLoadState<T>
    data class Error(val message: String) : DataLoadState<Nothing>
}

enum class MainTab(val label: String) {
    DASHBOARD("Beranda"),
    STUDENTS("Data ATS"),
    ARCHIVE("Arsip"),
    HISTORY("Riwayat")
}

class AtsViewModel(
    private val repository: AtsRepository,
    private val preferencesStore: PreferencesStore,
    private val currentUserId: String
) : ViewModel() {

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    private val _recordsState = MutableStateFlow<DataLoadState<List<AtsRecord>>>(DataLoadState.Loading)
    val recordsState: StateFlow<DataLoadState<List<AtsRecord>>> = _recordsState.asStateFlow()

    private val _archivesState = MutableStateFlow<DataLoadState<List<SemesterArchive>>>(DataLoadState.Loading)
    val archivesState: StateFlow<DataLoadState<List<SemesterArchive>>> = _archivesState.asStateFlow()

    private val _auditLogsState = MutableStateFlow<DataLoadState<List<AuditLog>>>(DataLoadState.Loading)
    val auditLogsState: StateFlow<DataLoadState<List<AuditLog>>> = _auditLogsState.asStateFlow()

    private val _backupsState = MutableStateFlow<DataLoadState<List<BackupRecord>>>(DataLoadState.Loading)
    val backupsState: StateFlow<DataLoadState<List<BackupRecord>>> = _backupsState.asStateFlow()

    private val _schoolsState = MutableStateFlow<List<UserProfile>>(emptyList())
    val schoolsState: StateFlow<List<UserProfile>> = _schoolsState.asStateFlow()

    private val _filterState = MutableStateFlow(FilterState())
    val filterState: StateFlow<FilterState> = _filterState.asStateFlow()

    private val _selectedArchiveSemester = MutableStateFlow(PasuruanRegions.currentDefaultSemester)
    val selectedArchiveSemester: StateFlow<String> = _selectedArchiveSemester.asStateFlow()

    private val _importPreview = MutableStateFlow<List<ImportedStudentDraft>?>(null)
    val importPreview: StateFlow<List<ImportedStudentDraft>?> = _importPreview.asStateFlow()

    private val _importPreviewTitle = MutableStateFlow("Pratinjau Impor Excel")
    val importPreviewTitle: StateFlow<String> = _importPreviewTitle.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val maskNisn: StateFlow<Boolean> = preferencesStore.maskNisnFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val filteredRecords: StateFlow<List<AtsRecord>> = combine(_recordsState, _filterState) { state, filter ->
        val list = (state as? DataLoadState.Success)?.data.orEmpty()
        val q = filter.searchQuery.trim().lowercase()
        list.filter { rec ->
            val matchQuery = q.isEmpty() ||
                rec.studentNameLower.contains(q) ||
                rec.studentName.lowercase().contains(q) ||
                rec.nisn.lowercase().contains(q) ||
                rec.schoolName.lowercase().contains(q)
            val matchSemester = filter.semester == "SEMUA" || rec.semester == filter.semester
            val matchCategory = filter.schoolCategory == null || rec.categoryEnum == filter.schoolCategory
            val matchKecamatan = filter.kecamatan == null || rec.kecamatan == filter.kecamatan
            val matchKelurahan = filter.kelurahan == null || rec.kelurahan == filter.kelurahan
            val matchAtsStatus = filter.atsStatus == null || rec.atsStatusEnum == filter.atsStatus
            val matchVerif = filter.verificationStatus == null || rec.verificationEnum == filter.verificationStatus
            matchQuery && matchSemester && matchCategory && matchKecamatan && matchKelurahan && matchAtsStatus && matchVerif
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val trendPoints: StateFlow<List<SemesterTrendPoint>> = combine(_recordsState, _archivesState) { recState, arcState ->
        val records = (recState as? DataLoadState.Success)?.data.orEmpty()
        val archives = (arcState as? DataLoadState.Success)?.data.orEmpty()
        val semesters = (PasuruanRegions.defaultSemesters +
            records.map { it.semester } +
            archives.map { it.semester }).distinct().sorted()

        semesters.map { sem ->
            val archived = archives.firstOrNull { it.semester == sem }
            val live = records.filter { it.semester == sem }
            val shortLbl = sem.replace("202", "2")
                .replace(" Ganjil", " Gjl")
                .replace(" Genap", " Gnp")
            if (archived != null && archived.locked && archived.totalAts > 0L) {
                SemesterTrendPoint(
                    semester = sem,
                    shortLabel = shortLbl,
                    total = archived.totalAts.toInt(),
                    returned = archived.returnedCount.toInt(),
                    verified = archived.verifiedCount.toInt(),
                    isArchivedSnapshot = true
                )
            } else {
                SemesterTrendPoint(
                    semester = sem,
                    shortLabel = shortLbl,
                    total = live.size,
                    returned = live.count { it.atsStatusEnum == AtsStatus.RETURNED_TO_SCHOOL },
                    verified = live.count { it.verificationEnum == VerificationStatus.VERIFIED },
                    isArchivedSnapshot = archived != null
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var dataJobs: MutableList<Job> = mutableListOf()
    private var profileJob: Job? = null

    init {
        bootstrapSession()
    }

    fun bootstrapSession() {
        profileJob?.cancel()
        stopDataListeners()
        _sessionState.value = SessionState.Loading
        profileJob = viewModelScope.launch {
            val isAdmin = repository.checkIsAdmin(currentUserId)
            if (isAdmin) {
                val ensured = repository.ensureAdminProfile()
                ensured.onFailure { err ->
                    _sessionState.value = SessionState.Error(
                        friendlyFirestoreMessage(err, "Gagal memuat profil Dinas Pendidikan.")
                    )
                    return@launch
                }
            }
            repository.observeUserProfile(currentUserId)
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Profile listener failed", fsErr ?: error)
                    _sessionState.value = SessionState.Error(
                        friendlyFirestoreMessage(fsErr ?: error, "Gagal memuat profil akun.")
                    )
                }
                .collect { profile ->
                    when {
                        profile == null || !profile.registered -> {
                            stopDataListeners()
                            _sessionState.value = SessionState.NeedsSchoolRegistration
                        }
                        else -> {
                            _sessionState.value = SessionState.Ready(profile)
                            startDataListeners(profile)
                        }
                    }
                }
        }
    }

    private fun stopDataListeners() {
        dataJobs.forEach { it.cancel() }
        dataJobs.clear()
    }

    private fun startDataListeners(profile: UserProfile) {
        if (dataJobs.isNotEmpty()) return
        val isAdmin = profile.isAdminDinas

        dataJobs += viewModelScope.launch {
            repository.observeAtsRecords(currentUserId, isAdmin)
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    _recordsState.value = DataLoadState.Error(
                        friendlyFirestoreMessage(fsErr ?: error, "Gagal memuat data ATS.")
                    )
                }
                .collect { _recordsState.value = DataLoadState.Success(it) }
        }

        dataJobs += viewModelScope.launch {
            repository.observeSemesterArchives(currentUserId)
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    _archivesState.value = DataLoadState.Error(
                        friendlyFirestoreMessage(fsErr ?: error, "Gagal memuat arsip semester.")
                    )
                }
                .collect { _archivesState.value = DataLoadState.Success(it) }
        }

        dataJobs += viewModelScope.launch {
            repository.observeAuditLogs(currentUserId, isAdmin)
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    _auditLogsState.value = DataLoadState.Error(
                        friendlyFirestoreMessage(fsErr ?: error, "Gagal memuat riwayat perubahan.")
                    )
                }
                .collect { _auditLogsState.value = DataLoadState.Success(it) }
        }

        dataJobs += viewModelScope.launch {
            repository.observeBackups(currentUserId, isAdmin)
                .catch { error ->
                    val fsErr = unwrapFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    _backupsState.value = DataLoadState.Error(
                        friendlyFirestoreMessage(fsErr ?: error, "Gagal memuat daftar cadangan.")
                    )
                }
                .collect { _backupsState.value = DataLoadState.Success(it) }
        }

        if (isAdmin) {
            dataJobs += viewModelScope.launch {
                repository.observeAllUsers(currentUserId)
                    .catch { error ->
                        val fsErr = unwrapFirestoreException(error)
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Failed observing schools list", fsErr ?: error)
                    }
                    .collect { _schoolsState.value = it }
            }
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun registerSchool(
        displayName: String,
        schoolName: String,
        schoolNpsn: String,
        schoolCategory: SchoolCategory,
        kecamatan: String,
        kelurahan: String,
        phone: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.registerSchoolProfile(
                displayName = displayName,
                schoolName = schoolName,
                schoolNpsn = schoolNpsn,
                schoolCategory = schoolCategory,
                kecamatan = kecamatan,
                kelurahan = kelurahan,
                phone = phone
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Akun sekolah ${it.schoolName} berhasil didaftarkan.")
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err, "Gagal menyimpan pendaftaran sekolah."))
            }
        }
    }

    fun updateFilter(transform: (FilterState) -> FilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun resetFilters() {
        _filterState.value = FilterState()
    }

    fun setSelectedArchiveSemester(semester: String) {
        _selectedArchiveSemester.value = semester
        viewModelScope.launch { preferencesStore.setActiveSemester(semester) }
    }

    fun toggleMaskNisn(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setMaskNisn(enabled) }
    }

    fun saveRecord(record: AtsRecord, existingId: String?, onDone: () -> Unit) {
        val profile = (_sessionState.value as? SessionState.Ready)?.profile ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveAtsRecord(record, profile, existingId)
            _isBusy.value = false
            res.onSuccess {
                _messages.tryEmit(
                    if (existingId.isNullOrBlank()) "Data siswa ${record.studentName} berhasil ditambahkan."
                    else "Data siswa ${record.studentName} berhasil diperbarui."
                )
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err, "Gagal menyimpan data siswa."))
            }
        }
    }

    fun verifyRecord(record: AtsRecord, status: VerificationStatus, note: String, onDone: () -> Unit) {
        val profile = (_sessionState.value as? SessionState.Ready)?.profile ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.verifyRecord(record, status, note, profile)
            _isBusy.value = false
            res.onSuccess {
                _messages.tryEmit("Status ${record.studentName} diperbarui: ${status.label}.")
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err, "Gagal memverifikasi data."))
            }
        }
    }

    fun toggleArchiveRecord(record: AtsRecord, archived: Boolean, onDone: () -> Unit) {
        val profile = (_sessionState.value as? SessionState.Ready)?.profile ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.setRecordArchived(record, archived, profile)
            _isBusy.value = false
            res.onSuccess {
                _messages.tryEmit(if (archived) "Data berhasil diarsipkan." else "Arsip data dibuka kembali.")
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err, "Gagal mengubah status arsip."))
            }
        }
    }

    fun deleteRecord(record: AtsRecord, onDone: () -> Unit) {
        val profile = (_sessionState.value as? SessionState.Ready)?.profile ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteAtsRecord(record, profile)
            _isBusy.value = false
            res.onSuccess {
                _messages.tryEmit("Data ${record.studentName} berhasil dihapus.")
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err, "Gagal menghapus data siswa."))
            }
        }
    }

    fun archiveSemesterSnapshot(semester: String, locked: Boolean, notes: String) {
        val profile = (_sessionState.value as? SessionState.Ready)?.profile ?: return
        val allRecords = (_recordsState.value as? DataLoadState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveSemesterArchiveSnapshot(semester, allRecords, locked, notes, profile)
            _isBusy.value = false
            res.onSuccess {
                _messages.tryEmit("Arsip semester $semester berhasil disimpan.")
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err, "Gagal menyimpan arsip semester."))
            }
        }
    }

    fun handleImportFile(context: Context, uri: Uri) {
        val profile = (_sessionState.value as? SessionState.Ready)?.profile ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = withContext(Dispatchers.IO) {
                ExcelPdfExportHelper.parseExcelOrCsv(context, uri, profile)
            }
            _isBusy.value = false
            res.onSuccess { drafts ->
                _importPreviewTitle.value = "Pratinjau Impor Excel/CSV"
                _importPreview.value = drafts
            }.onFailure { err ->
                _messages.tryEmit("Gagal membaca file Excel/CSV: ${err.localizedMessage ?: "Format tidak dikenali"}")
            }
        }
    }

    fun handleRestoreJsonBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = withContext(Dispatchers.IO) {
                ExcelPdfExportHelper.parseJsonBackup(context, uri)
            }
            _isBusy.value = false
            res.onSuccess { (status, drafts) ->
                _importPreviewTitle.value = "Pulihkan Cadangan ($status)"
                _importPreview.value = drafts
            }.onFailure { err ->
                _messages.tryEmit("Gagal membaca file cadangan JSON: ${err.localizedMessage ?: "File tidak valid"}")
            }
        }
    }

    fun dismissImportPreview() {
        _importPreview.value = null
    }

    fun confirmImportDrafts() {
        val profile = (_sessionState.value as? SessionState.Ready)?.profile ?: return
        val drafts = _importPreview.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.importBatchRecords(drafts, profile)
            _isBusy.value = false
            _importPreview.value = null
            res.onSuccess { count ->
                _messages.tryEmit("$count data siswa berhasil diimpor ke database cloud.")
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err, "Gagal mengimpor data ke cloud."))
            }
        }
    }

    fun exportExcel(context: Context, uri: Uri, templateOnly: Boolean = false, semesterOverride: String? = null) {
        val profile = (_sessionState.value as? SessionState.Ready)?.profile ?: return
        val allRecords = (_recordsState.value as? DataLoadState.Success)?.data.orEmpty()
        val records = when {
            templateOnly -> emptyList()
            semesterOverride != null -> allRecords.filter { it.semester == semesterOverride }
            else -> filteredRecords.value.ifEmpty { allRecords }
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = withContext(Dispatchers.IO) {
                ExcelPdfExportHelper.exportXlsx(context, uri, records, templateOnly)
            }
            _isBusy.value = false
            res.onSuccess { checksum ->
                if (templateOnly) {
                    _messages.tryEmit("Template Excel (.xlsx) berhasil diunduh.")
                } else {
                    repository.recordBackup(
                        label = "Ekspor Excel (${semesterOverride ?: "Terfilter"})",
                        semester = semesterOverride ?: _filterState.value.semester,
                        recordCount = records.size,
                        format = "EXCEL_LOCAL",
                        checksum = checksum,
                        profile = profile
                    )
                    _messages.tryEmit("Laporan Excel (${records.size} baris) berhasil diekspor.")
                }
            }.onFailure { err ->
                _messages.tryEmit("Gagal mengekspor Excel: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    fun exportPdf(context: Context, uri: Uri, semesterOverride: String? = null) {
        val profile = (_sessionState.value as? SessionState.Ready)?.profile ?: return
        val allRecords = (_recordsState.value as? DataLoadState.Success)?.data.orEmpty()
        val records = if (semesterOverride != null) {
            allRecords.filter { it.semester == semesterOverride }
        } else {
            filteredRecords.value.ifEmpty { allRecords }
        }
        val semLabel = semesterOverride ?: _filterState.value.semester.let { if (it == "SEMUA") "Semua Semester" else it }
        val scope = if (profile.isAdminDinas) "Seluruh Kota Pasuruan" else profile.schoolName
        viewModelScope.launch {
            _isBusy.value = true
            val res = withContext(Dispatchers.IO) {
                ExcelPdfExportHelper.exportPdf(context, uri, records, semLabel, scope)
            }
            _isBusy.value = false
            res.onSuccess { checksum ->
                repository.recordBackup(
                    label = "Laporan PDF ($semLabel)",
                    semester = semLabel,
                    recordCount = records.size,
                    format = "PDF_REPORT",
                    checksum = checksum,
                    profile = profile
                )
                _messages.tryEmit("Laporan PDF resmi (${records.size} data) berhasil disimpan.")
            }.onFailure { err ->
                _messages.tryEmit("Gagal membuat PDF: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    fun exportJsonBackup(context: Context, uri: Uri) {
        val profile = (_sessionState.value as? SessionState.Ready)?.profile ?: return
        val allRecords = (_recordsState.value as? DataLoadState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val res = withContext(Dispatchers.IO) {
                ExcelPdfExportHelper.exportJsonBackup(context, uri, allRecords, profile, _selectedArchiveSemester.value)
            }
            _isBusy.value = false
            res.onSuccess { (checksum, count) ->
                repository.recordBackup(
                    label = "Cadangan JSON Terverifikasi",
                    semester = "Semua Semester",
                    recordCount = count,
                    format = "JSON_LOCAL",
                    checksum = checksum,
                    profile = profile
                )
                _messages.tryEmit("Cadangan JSON ($count data, checksum $checksum) berhasil disimpan.")
            }.onFailure { err ->
                _messages.tryEmit("Gagal membuat cadangan JSON: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    fun createCloudBackupCheckpoint(label: String) {
        val profile = (_sessionState.value as? SessionState.Ready)?.profile ?: return
        val allRecords = (_recordsState.value as? DataLoadState.Success)?.data.orEmpty()
        val digestSource = allRecords.joinToString("|") { "${it.id}:${it.nisn}:${it.updatedAt?.seconds ?: 0}" }
        val checksum = ExcelPdfExportHelper.sha256Short(digestSource.toByteArray(Charsets.UTF_8))
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.recordBackup(
                label = label.ifBlank { "Titik Cadangan Cloud" },
                semester = _selectedArchiveSemester.value,
                recordCount = allRecords.size,
                format = "CLOUD_METADATA",
                checksum = checksum,
                profile = profile
            )
            _isBusy.value = false
            res.onSuccess {
                _messages.tryEmit("Titik cadangan cloud berhasil dicatat (SHA-256: $checksum).")
            }.onFailure { err ->
                _messages.tryEmit(friendlyFirestoreMessage(err, "Gagal mencatat cadangan cloud."))
            }
        }
    }

    fun clearSessionListeners() {
        profileJob?.cancel()
        stopDataListeners()
    }

    override fun onCleared() {
        super.onCleared()
        clearSessionListeners()
    }

    private companion object {
        const val TAG = "AtsViewModel"
    }
}
