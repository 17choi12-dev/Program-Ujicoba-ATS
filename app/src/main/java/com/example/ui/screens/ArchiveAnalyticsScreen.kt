package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AtsRecord
import com.example.data.AtsStatus
import com.example.data.PasuruanRegions
import com.example.data.SchoolCategory
import com.example.data.SemesterArchive
import com.example.data.SemesterTrendPoint
import com.example.data.UserProfile
import com.example.data.VerificationStatus
import com.example.ui.components.BarDatum
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.HorizontalBreakdownChart
import com.example.ui.components.KecamatanColumnChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.SemesterTrendChart
import com.example.ui.components.accentPaletteForJenjang
import com.example.ui.components.formatTimestampId
import com.example.ui.theme.AccentGold
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusReturned
import com.example.ui.theme.StatusRevision
import com.example.ui.theme.StatusVerified

@Composable
fun ArchiveAnalyticsScreen(
    profile: UserProfile,
    records: List<AtsRecord>,
    archives: List<SemesterArchive>,
    trendPoints: List<SemesterTrendPoint>,
    selectedSemester: String,
    isBusy: Boolean,
    onSelectSemester: (String) -> Unit,
    onCreateSnapshot: (String, Boolean, String) -> Unit,
    onExportSemesterExcel: (String) -> Unit,
    onExportSemesterPdf: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var archiveNote by remember(selectedSemester) { mutableStateOf("") }
    val semesterRecords = remember(records, selectedSemester) {
        records.filter { it.semester == selectedSemester }
    }
    val existingArchive = remember(archives, selectedSemester) {
        archives.firstOrNull { it.semester == selectedSemester }
    }
    val jenjangPalette = accentPaletteForJenjang()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Multi-semester trend chart
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "Grafik Perkembangan ATS",
                        subtitle = "Perbandingan antar semester di Kota Pasuruan"
                    )
                    Spacer(Modifier.height(8.dp))
                    SemesterTrendChart(points = trendPoints)
                }
            }
        }

        // Semester Picker & Export Actions
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "Arsip Data per Semester",
                        subtitle = if (existingArchive?.locked == true) {
                            "Arsip terkunci • ${existingArchive.totalAts} data tercatat"
                        } else {
                            "${semesterRecords.size} data pada semester terpilih"
                        }
                    )
                    DropdownSelectorField(
                        label = "Pilih Semester",
                        selectedValue = selectedSemester,
                        options = PasuruanRegions.defaultSemesters,
                        onSelected = onSelectSemester
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onExportSemesterExcel(selectedSemester) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Outlined.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Excel Semester")
                        }
                        OutlinedButton(
                            onClick = { onExportSemesterPdf(selectedSemester) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF Semester")
                        }
                    }

                    if (profile.isAdminDinas) {
                        OutlinedTextField(
                            value = archiveNote,
                            onValueChange = { archiveNote = it.take(400) },
                            label = { Text("Catatan Arsip Semester (Opsional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onCreateSnapshot(selectedSemester, false, archiveNote) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Simpan Snapshot")
                            }
                            Button(
                                onClick = { onCreateSnapshot(selectedSemester, true, archiveNote) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Kunci Arsip")
                            }
                        }
                    }
                }
            }
        }

        // Breakdown for selected semester: Jenjang & Status ATS
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(
                        title = "Rekap Status ATS ($selectedSemester)",
                        subtitle = "${semesterRecords.count { it.verificationEnum == VerificationStatus.VERIFIED }} terverifikasi dari ${semesterRecords.size} data"
                    )
                    HorizontalBreakdownChart(
                        items = listOf(
                            BarDatum("Putus Sekolah", semesterRecords.count { it.atsStatusEnum == AtsStatus.DROP_OUT }, StatusRevision),
                            BarDatum("Belum Pernah Sekolah", semesterRecords.count { it.atsStatusEnum == AtsStatus.NEVER_ENROLLED }, StatusPending),
                            BarDatum("Lulus Tidak Melanjutkan", semesterRecords.count { it.atsStatusEnum == AtsStatus.NOT_CONTINUING }, MaterialTheme.colorScheme.primary),
                            BarDatum("Kembali Bersekolah", semesterRecords.count { it.atsStatusEnum == AtsStatus.RETURNED_TO_SCHOOL }, StatusReturned)
                        )
                    )
                }
            }
        }

        // Breakdown by Jenjang & Kecamatan for selected semester
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(title = "Jenjang Sekolah ($selectedSemester)")
                    Spacer(Modifier.height(12.dp))
                    HorizontalBreakdownChart(
                        items = SchoolCategory.entries.mapIndexed { idx, cat ->
                            BarDatum(cat.label, semesterRecords.count { it.categoryEnum == cat }, jenjangPalette[idx % jenjangPalette.size])
                        }
                    )
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(title = "4 Kecamatan ($selectedSemester)")
                    val kecColors = listOf(MaterialTheme.colorScheme.primary, StatusReturned, AccentGold, StatusVerified)
                    KecamatanColumnChart(
                        items = PasuruanRegions.kecamatanList.mapIndexed { i, kec ->
                            BarDatum(kec, semesterRecords.count { it.kecamatan == kec }, kecColors[i % kecColors.size])
                        }
                    )
                }
            }
        }

        // Cause factor breakdown
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(title = "Faktor Penyebab ATS ($selectedSemester)")
                    Spacer(Modifier.height(12.dp))
                    val groupedReasons = PasuruanRegions.atsReasons
                        .map { r -> BarDatum(r, semesterRecords.count { it.reason == r }, MaterialTheme.colorScheme.primary) }
                        .filter { it.count > 0 }
                        .sortedByDescending { it.count }
                    if (groupedReasons.isEmpty()) {
                        Text(
                            text = "Belum ada data faktor penyebab untuk semester ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        HorizontalBreakdownChart(items = groupedReasons)
                    }
                }
            }
        }

        // Saved Semester Archive Snapshots
        item {
            SectionHeader(title = "Daftar Snapshot Arsip Resmi", subtitle = "Snapshot agregat yang tersimpan di cloud")
        }
        if (archives.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = if (profile.isAdminDinas) {
                            "Belum ada snapshot tersimpan. Gunakan tombol Simpan Snapshot atau Kunci Arsip di atas."
                        } else {
                            "Belum ada arsip semester resmi yang diterbitkan Dinas Pendidikan."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(archives, key = { it.id.ifEmpty { it.semester } }) { arc ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = arc.semester,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (arc.locked) StatusVerified.copy(alpha = 0.14f) else StatusPending.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (arc.locked) "Terkunci" else "Terbuka",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (arc.locked) StatusVerified else StatusPending,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "Total ${arc.totalAts} ATS • Terverifikasi ${arc.verifiedCount} • Kembali Sekolah ${arc.returnedCount}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (!arc.notes.isNullOrBlank()) {
                            Text(
                                text = arc.notes.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Diperbarui: ${formatTimestampId(arc.updatedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
