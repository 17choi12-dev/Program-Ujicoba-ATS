package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.AtsRecord
import com.example.data.AtsRepository
import com.example.data.PreferencesStore
import com.example.data.VerificationStatus
import com.example.ui.screens.ArchiveAnalyticsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryProtectionScreen
import com.example.ui.screens.ImportPreviewDialog
import com.example.ui.screens.SchoolRegistrationScreen
import com.example.ui.screens.StudentDetailSheet
import com.example.ui.screens.StudentFormSheet
import com.example.ui.screens.StudentsScreen
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AtsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                AtsViewModel(
                    repository = AtsRepository(db),
                    preferencesStore = PreferencesStore(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val recordsState by viewModel.recordsState.collectAsStateWithLifecycle()
    val archivesState by viewModel.archivesState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val backupsState by viewModel.backupsState.collectAsStateWithLifecycle()
    val schools by viewModel.schoolsState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val filteredRecords by viewModel.filteredRecords.collectAsStateWithLifecycle()
    val trendPoints by viewModel.trendPoints.collectAsStateWithLifecycle()
    val selectedArchiveSemester by viewModel.selectedArchiveSemester.collectAsStateWithLifecycle()
    val maskNisn by viewModel.maskNisn.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()
    val importPreviewTitle by viewModel.importPreviewTitle.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val performSignOut: () -> Unit = {
        viewModel.clearSessionListeners()
        signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
    }

    when (val session = sessionState) {
        SessionState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Menyiapkan akun ATS Pasuruan...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is SessionState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Gagal Memuat Akun",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = session.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(16.dp))
                        Row {
                            Button(onClick = { viewModel.bootstrapSession() }) {
                                Text("Coba Lagi")
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = performSignOut) {
                                Text("Keluar")
                            }
                        }
                    }
                }
            }
        }

        SessionState.NeedsSchoolRegistration -> {
            SchoolRegistrationScreen(
                email = userEmail,
                initialDisplayName = userDisplayName,
                isBusy = isBusy,
                onSubmit = { name, school, npsn, cat, kec, kel, phone ->
                    viewModel.registerSchool(name, school, npsn, cat, kec, kel, phone)
                },
                onSignOut = performSignOut
            )
        }

        is SessionState.Ready -> {
            val profile = session.profile
            val allRecords = (recordsState as? DataLoadState.Success)?.data.orEmpty()
            val archives = (archivesState as? DataLoadState.Success)?.data.orEmpty()
            val auditLogs = (auditLogsState as? DataLoadState.Success)?.data.orEmpty()
            val backups = (backupsState as? DataLoadState.Success)?.data.orEmpty()

            var activeTab by remember { mutableStateOf(MainTab.DASHBOARD) }
            var showFormSheet by remember { mutableStateOf(false) }
            var editingRecord by remember { mutableStateOf<AtsRecord?>(null) }
            var detailRecord by remember { mutableStateOf<AtsRecord?>(null) }
            var pendingExportSemester by remember { mutableStateOf<String?>(null) }

            BackHandler(enabled = activeTab != MainTab.DASHBOARD) {
                activeTab = MainTab.DASHBOARD
            }

            val dateStamp = remember {
                SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            }

            // Zero-permission Storage Access Framework (SAF) launchers
            val importExcelLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) viewModel.handleImportFile(context, uri)
            }
            val restoreJsonLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) viewModel.handleRestoreJsonBackup(context, uri)
            }
            val exportExcelLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                )
            ) { uri ->
                if (uri != null) {
                    viewModel.exportExcel(context, uri, templateOnly = false, semesterOverride = pendingExportSemester)
                }
                pendingExportSemester = null
            }
            val exportTemplateLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                )
            ) { uri ->
                if (uri != null) viewModel.exportExcel(context, uri, templateOnly = true)
            }
            val exportPdfLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/pdf")
            ) { uri ->
                if (uri != null) {
                    viewModel.exportPdf(context, uri, semesterOverride = pendingExportSemester)
                }
                pendingExportSemester = null
            }
            val exportJsonBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) viewModel.exportJsonBackup(context, uri)
            }

            val triggerImportExcel: () -> Unit = {
                importExcelLauncher.launch(
                    arrayOf(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "text/csv",
                        "text/comma-separated-values",
                        "application/octet-stream",
                        "*/*"
                    )
                )
            }
            val triggerExportExcel: (String?) -> Unit = { sem ->
                pendingExportSemester = sem
                val suffix = sem?.replace("/", "-")?.replace(" ", "_") ?: dateStamp
                exportExcelLauncher.launch("Laporan_ATS_Pasuruan_$suffix.xlsx")
            }
            val triggerExportPdf: (String?) -> Unit = { sem ->
                pendingExportSemester = sem
                val suffix = sem?.replace("/", "-")?.replace(" ", "_") ?: dateStamp
                exportPdfLauncher.launch("Laporan_ATS_Pasuruan_$suffix.pdf")
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                val navItems = listOf(
                    Triple(MainTab.DASHBOARD, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
                    Triple(MainTab.STUDENTS, Icons.Filled.Groups, Icons.Outlined.Groups),
                    Triple(MainTab.ARCHIVE, Icons.Filled.Analytics, Icons.Outlined.Analytics),
                    Triple(MainTab.HISTORY, Icons.Filled.History, Icons.Outlined.History)
                )

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        text = when (activeTab) {
                                            MainTab.DASHBOARD -> "ATS Pasuruan"
                                            MainTab.STUDENTS -> "Data Siswa ATS"
                                            MainTab.ARCHIVE -> "Arsip & Grafik"
                                            MainTab.HISTORY -> "Riwayat & Keamanan"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (profile.isAdminDinas) "Admin Dinas Pendidikan" else profile.schoolName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            actions = {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .padding(end = 12.dp)
                                            .size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    IconButton(onClick = { viewModel.bootstrapSession() }) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = "Segarkan data")
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    },
                    floatingActionButton = {
                        if (activeTab == MainTab.DASHBOARD || activeTab == MainTab.STUDENTS) {
                            FloatingActionButton(
                                onClick = {
                                    editingRecord = null
                                    showFormSheet = true
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_add_student")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Tambah data ATS")
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar {
                                navItems.forEach { (tab, filledIcon, outlinedIcon) ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) filledIcon else outlinedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail {
                                navItems.forEach { (tab, filledIcon, outlinedIcon) ->
                                    val selected = activeTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) filledIcon else outlinedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }

                        when (activeTab) {
                            MainTab.DASHBOARD -> DashboardScreen(
                                profile = profile,
                                records = allRecords,
                                auditLogs = auditLogs,
                                trendPoints = trendPoints,
                                onAddStudent = {
                                    editingRecord = null
                                    showFormSheet = true
                                },
                                onImportExcel = triggerImportExcel,
                                onDownloadTemplate = {
                                    exportTemplateLauncher.launch("Template_Impor_ATS_Pasuruan.xlsx")
                                },
                                onExportExcel = { triggerExportExcel(null) },
                                onExportPdf = { triggerExportPdf(null) },
                                onOpenPendingQueue = {
                                    viewModel.updateFilter {
                                        it.copy(
                                            verificationStatus = if (profile.isAdminDinas) VerificationStatus.PENDING
                                            else VerificationStatus.REVISION_NEEDED
                                        )
                                    }
                                    activeTab = MainTab.STUDENTS
                                },
                                onOpenStudents = { activeTab = MainTab.STUDENTS },
                                onOpenArchive = { activeTab = MainTab.ARCHIVE },
                                onOpenHistory = { activeTab = MainTab.HISTORY },
                                modifier = Modifier.weight(1f)
                            )

                            MainTab.STUDENTS -> StudentsScreen(
                                records = filteredRecords,
                                totalCount = allRecords.size,
                                filterState = filterState,
                                maskNisn = maskNisn,
                                onUpdateFilter = viewModel::updateFilter,
                                onResetFilters = viewModel::resetFilters,
                                onSelectRecord = { detailRecord = it },
                                onAddStudent = {
                                    editingRecord = null
                                    showFormSheet = true
                                },
                                onImportExcel = triggerImportExcel,
                                onExportExcel = { triggerExportExcel(null) },
                                onExportPdf = { triggerExportPdf(null) },
                                modifier = Modifier.weight(1f)
                            )

                            MainTab.ARCHIVE -> ArchiveAnalyticsScreen(
                                profile = profile,
                                records = allRecords,
                                archives = archives,
                                trendPoints = trendPoints,
                                selectedSemester = selectedArchiveSemester,
                                isBusy = isBusy,
                                onSelectSemester = viewModel::setSelectedArchiveSemester,
                                onCreateSnapshot = { sem, locked, note ->
                                    viewModel.archiveSemesterSnapshot(sem, locked, note)
                                },
                                onExportSemesterExcel = { sem -> triggerExportExcel(sem) },
                                onExportSemesterPdf = { sem -> triggerExportPdf(sem) },
                                modifier = Modifier.weight(1f)
                            )

                            MainTab.HISTORY -> HistoryProtectionScreen(
                                profile = profile,
                                auditLogs = auditLogs,
                                backups = backups,
                                schools = schools,
                                maskNisn = maskNisn,
                                isBusy = isBusy,
                                onToggleMaskNisn = viewModel::toggleMaskNisn,
                                onCreateCloudBackup = {
                                    viewModel.createCloudBackupCheckpoint("Cadangan Cloud $dateStamp")
                                },
                                onExportJsonBackup = {
                                    exportJsonBackupLauncher.launch("Backup_ATS_Pasuruan_$dateStamp.json")
                                },
                                onRestoreJsonBackup = {
                                    restoreJsonLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onSignOut = performSignOut,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (showFormSheet) {
                StudentFormSheet(
                    profile = profile,
                    editingRecord = editingRecord,
                    isBusy = isBusy,
                    onDismiss = {
                        showFormSheet = false
                        editingRecord = null
                    },
                    onSave = { updated, existingId ->
                        viewModel.saveRecord(updated, existingId) {
                            showFormSheet = false
                            editingRecord = null
                        }
                    }
                )
            }

            detailRecord?.let { rec ->
                // Keep synced with live Firestore snapshot if updated
                val liveRec = allRecords.firstOrNull { it.id == rec.id } ?: rec
                StudentDetailSheet(
                    record = liveRec,
                    profile = profile,
                    maskNisn = maskNisn,
                    isBusy = isBusy,
                    onDismiss = { detailRecord = null },
                    onEdit = {
                        editingRecord = liveRec
                        detailRecord = null
                        showFormSheet = true
                    },
                    onDelete = {
                        viewModel.deleteRecord(liveRec) {
                            detailRecord = null
                        }
                    },
                    onVerify = { status, note ->
                        viewModel.verifyRecord(liveRec, status, note) {
                            detailRecord = null
                        }
                    },
                    onToggleArchive = { archived ->
                        viewModel.toggleArchiveRecord(liveRec, archived) {
                            detailRecord = null
                        }
                    }
                )
            }

            importPreview?.let { drafts ->
                ImportPreviewDialog(
                    title = importPreviewTitle,
                    drafts = drafts,
                    isBusy = isBusy,
                    onDismiss = viewModel::dismissImportPreview,
                    onConfirmImport = viewModel::confirmImportDrafts
                )
            }
        }
    }
}
