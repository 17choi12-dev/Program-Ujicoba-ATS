package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AtsRecord
import com.example.data.AtsStatus
import com.example.data.FilterState
import com.example.data.ImportedStudentDraft
import com.example.data.PasuruanRegions
import com.example.data.SchoolCategory
import com.example.data.VerificationStatus
import com.example.ui.components.AtsStatusBadge
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStudentsIllustrationCard
import com.example.ui.components.SchoolCategoryPill
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusRevision
import com.example.ui.theme.StatusVerified

@Composable
fun StudentsScreen(
    records: List<AtsRecord>,
    totalCount: Int,
    filterState: FilterState,
    maskNisn: Boolean,
    onUpdateFilter: ((FilterState) -> FilterState) -> Unit,
    onResetFilters: () -> Unit,
    onSelectRecord: (AtsRecord) -> Unit,
    onAddStudent: () -> Unit,
    onImportExcel: () -> Unit,
    onExportExcel: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdvancedFilters by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Search Bar + Filter Button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
                    placeholder = { Text("Cari nama siswa, NISN, sekolah...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Cari") },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onUpdateFilter { it.copy(searchQuery = "") } }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Hapus pencarian")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("students_search_input")
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (showAdvancedFilters || filterState.activeFilterCount > 0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = { showAdvancedFilters = !showAdvancedFilters },
                        modifier = Modifier.testTag("students_filter_toggle")
                    ) {
                        Icon(
                            Icons.Outlined.FilterList,
                            contentDescription = "Filter lanjutan",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Quick status filter chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterState.verificationStatus == null,
                        onClick = { onUpdateFilter { it.copy(verificationStatus = null) } },
                        label = { Text("Semua (${records.size}/$totalCount)") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterState.verificationStatus == VerificationStatus.PENDING,
                        onClick = {
                            onUpdateFilter {
                                it.copy(
                                    verificationStatus = if (it.verificationStatus == VerificationStatus.PENDING) null
                                    else VerificationStatus.PENDING
                                )
                            }
                        },
                        label = { Text("Menunggu") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterState.verificationStatus == VerificationStatus.VERIFIED,
                        onClick = {
                            onUpdateFilter {
                                it.copy(
                                    verificationStatus = if (it.verificationStatus == VerificationStatus.VERIFIED) null
                                    else VerificationStatus.VERIFIED
                                )
                            }
                        },
                        label = { Text("Terverifikasi") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterState.verificationStatus == VerificationStatus.REVISION_NEEDED,
                        onClick = {
                            onUpdateFilter {
                                it.copy(
                                    verificationStatus = if (it.verificationStatus == VerificationStatus.REVISION_NEEDED) null
                                    else VerificationStatus.REVISION_NEEDED
                                )
                            }
                        },
                        label = { Text("Perlu Revisi") }
                    )
                }
                if (filterState.activeFilterCount > 0) {
                    item {
                        TextButton(onClick = onResetFilters) {
                            Text("Reset (${filterState.activeFilterCount})")
                        }
                    }
                }
            }

            // Expandable Advanced Filters (Jenjang, 4 Kecamatan, 34 Kelurahan, Status ATS, Semester)
            AnimatedVisibility(visible = showAdvancedFilters) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DropdownSelectorField(
                                label = "Jenjang",
                                selectedValue = filterState.schoolCategory?.label ?: "Semua Jenjang",
                                options = listOf("Semua Jenjang") + SchoolCategory.entries.map { it.label },
                                onSelected = { lbl ->
                                    onUpdateFilter {
                                        it.copy(
                                            schoolCategory = SchoolCategory.entries.firstOrNull { c -> c.label == lbl }
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            DropdownSelectorField(
                                label = "Semester",
                                selectedValue = if (filterState.semester == "SEMUA") "Semua Semester" else filterState.semester,
                                options = listOf("Semua Semester") + PasuruanRegions.defaultSemesters,
                                onSelected = { lbl ->
                                    onUpdateFilter {
                                        it.copy(semester = if (lbl == "Semua Semester") "SEMUA" else lbl)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DropdownSelectorField(
                                label = "Kecamatan",
                                selectedValue = filterState.kecamatan ?: "Semua Kecamatan",
                                options = listOf("Semua Kecamatan") + PasuruanRegions.kecamatanList,
                                onSelected = { lbl ->
                                    val kec = lbl.takeIf { it != "Semua Kecamatan" }
                                    onUpdateFilter { it.copy(kecamatan = kec, kelurahan = null) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            val kelList = filterState.kecamatan?.let { PasuruanRegions.kelurahanFor(it) }
                                ?: PasuruanRegions.allKelurahan
                            DropdownSelectorField(
                                label = "Kelurahan",
                                selectedValue = filterState.kelurahan ?: "Semua Kelurahan",
                                options = listOf("Semua Kelurahan") + kelList,
                                onSelected = { lbl ->
                                    val kel = lbl.takeIf { it != "Semua Kelurahan" }
                                    onUpdateFilter { it.copy(kelurahan = kel) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        DropdownSelectorField(
                            label = "Status ATS",
                            selectedValue = filterState.atsStatus?.label ?: "Semua Status ATS",
                            options = listOf("Semua Status ATS") + AtsStatus.entries.map { it.label },
                            onSelected = { lbl ->
                                onUpdateFilter {
                                    it.copy(atsStatus = AtsStatus.entries.firstOrNull { s -> s.label == lbl })
                                }
                            }
                        )
                    }
                }
            }

            // Compact Import/Export toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onImportExcel,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("students_import_excel")
                ) {
                    Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Impor", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExportExcel,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("students_export_excel")
                ) {
                    Icon(Icons.Outlined.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Excel", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExportPdf,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("students_export_pdf")
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }

        // Student list
        if (records.isEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)
            ) {
                item {
                    EmptyStudentsIllustrationCard(
                        title = if (totalCount == 0) "Belum Ada Data ATS" else "Data Tidak Ditemukan",
                        subtitle = if (totalCount == 0) {
                            "Tambahkan data siswa secara manual atau impor file Excel (.xlsx / .csv) untuk mulai mendata."
                        } else {
                            "Coba ubah kata kunci pencarian nama/NISN atau reset filter aktif."
                        },
                        action = {
                            if (totalCount == 0) {
                                Button(onClick = onAddStudent) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tambah Data Pertama")
                                }
                            } else {
                                OutlinedButton(onClick = onResetFilters) {
                                    Text("Reset Semua Filter")
                                }
                            }
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(records, key = { it.id.ifEmpty { it.nisn + it.studentName } }) { record ->
                    StudentRecordCard(
                        record = record,
                        maskNisn = maskNisn,
                        onClick = { onSelectRecord(record) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentRecordCard(
    record: AtsRecord,
    maskNisn: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.studentName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "NISN ${record.maskedNisn(maskNisn)} • ${record.schoolName}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                VerificationBadge(status = record.verificationEnum)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AtsStatusBadge(status = record.atsStatusEnum)
                SchoolCategoryPill(category = record.categoryEnum)
                Spacer(Modifier.weight(1f))
                Text(
                    text = record.semester.replace("202", "2"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Kec. ${record.kecamatan}, Kel. ${record.kelurahan} • ${record.reason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ImportPreviewDialog(
    title: String,
    drafts: List<ImportedStudentDraft>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmImport: () -> Unit
) {
    val validCount = drafts.count { it.isValid }
    val invalidCount = drafts.size - validCount

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "$validCount valid",
                        style = MaterialTheme.typography.labelLarge,
                        color = StatusVerified,
                        fontWeight = FontWeight.Bold
                    )
                    if (invalidCount > 0) {
                        Text(
                            text = "$invalidCount dilewati",
                            style = MaterialTheme.typography.labelLarge,
                            color = StatusRevision,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(drafts.take(40)) { d ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = if (d.isValid) {
                                StatusVerified.copy(alpha = 0.08f)
                            } else {
                                StatusRevision.copy(alpha = 0.08f)
                            }
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "Baris ${d.rowNumber}: ${d.studentName.ifBlank { "(Tanpa nama)" }} (${d.nisn})",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = d.validationError ?: "${d.schoolCategory.label} • ${d.kecamatan}/${d.kelurahan} • ${d.atsStatus.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (d.isValid) MaterialTheme.colorScheme.onSurfaceVariant else StatusRevision
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmImport,
                enabled = !isBusy && validCount > 0
            ) {
                Text("Impor $validCount Data")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Batal")
            }
        }
    )
}
