package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AtsRecord
import com.example.data.AtsStatus
import com.example.data.AuditLog
import com.example.data.PasuruanRegions
import com.example.data.SchoolCategory
import com.example.data.SemesterTrendPoint
import com.example.data.UserProfile
import com.example.data.VerificationStatus
import com.example.ui.components.BarDatum
import com.example.ui.components.HorizontalBreakdownChart
import com.example.ui.components.KecamatanColumnChart
import com.example.ui.components.KpiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SemesterTrendChart
import com.example.ui.components.accentPaletteForJenjang
import com.example.ui.components.formatTimestampId
import com.example.ui.theme.AccentGold
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusReturned
import com.example.ui.theme.StatusRevision
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.TealPrimary

@Composable
fun DashboardScreen(
    profile: UserProfile,
    records: List<AtsRecord>,
    auditLogs: List<AuditLog>,
    trendPoints: List<SemesterTrendPoint>,
    onAddStudent: () -> Unit,
    onImportExcel: () -> Unit,
    onDownloadTemplate: () -> Unit,
    onExportExcel: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenPendingQueue: () -> Unit,
    onOpenStudents: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = records.size
    val verified = records.count { it.verificationEnum == VerificationStatus.VERIFIED }
    val pending = records.count { it.verificationEnum == VerificationStatus.PENDING }
    val revision = records.count { it.verificationEnum == VerificationStatus.REVISION_NEEDED }
    val returned = records.count { it.atsStatusEnum == AtsStatus.RETURNED_TO_SCHOOL }
    val jenjangPalette = accentPaletteForJenjang()

    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_pasuruan) else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_pasuruan,
                    contentDescription = "Banner Kota Pasuruan",
                    placeholder = heroPreview,
                    error = heroPreview,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    TealPrimary.copy(alpha = 0.92f),
                                    TealPrimary.copy(alpha = 0.62f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = AccentGold.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = if (profile.isAdminDinas) "ADMINISTRATOR DINAS PENDIDIKAN" else profile.categoryLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2B1A00),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Column {
                        Text(
                            text = profile.schoolName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (profile.isAdminDinas) {
                                "Pantau & verifikasi ATS di 4 kecamatan, 34 kelurahan"
                            } else {
                                "NPSN ${profile.schoolNpsn} • Kec. ${profile.kecamatan}, Kel. ${profile.kelurahan}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2x2 KPI Summary
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Total Data ATS",
                        value = "$total",
                        subtitle = "Aktif & terarsip",
                        icon = Icons.Outlined.Groups,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenStudents)
                    )
                    KpiCard(
                        title = "Terverifikasi",
                        value = "$verified",
                        subtitle = "Disetujui Dinas",
                        icon = Icons.Outlined.CheckCircle,
                        tint = StatusVerified,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenStudents)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Menunggu Verifikasi",
                        value = "$pending",
                        subtitle = if (revision > 0) "$revision perlu perbaikan" else "Antrian Dinas",
                        icon = Icons.Outlined.HourglassEmpty,
                        tint = StatusPending,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenPendingQueue)
                    )
                    KpiCard(
                        title = "Kembali Sekolah",
                        value = "$returned",
                        subtitle = "Anak tertangani",
                        icon = Icons.Outlined.School,
                        tint = StatusReturned,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenStudents)
                    )
                }
            }
        }

        // Alert banner for Dinas Pending Verification Queue or School Revision Needed
        if ((profile.isAdminDinas && pending > 0) || (!profile.isAdminDinas && revision > 0)) {
            item {
                val isRevAlert = !profile.isAdminDinas && revision > 0
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenPendingQueue),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isRevAlert) StatusRevision.copy(alpha = 0.1f) else StatusPending.copy(alpha = 0.12f),
                    border = BorderStroke(
                        1.dp,
                        if (isRevAlert) StatusRevision.copy(alpha = 0.35f) else StatusPending.copy(alpha = 0.35f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isRevAlert) Icons.Outlined.ErrorOutline else Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = if (isRevAlert) StatusRevision else StatusPending,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRevAlert) "$revision Data Perlu Perbaikan" else "$pending Data Menunggu Verifikasi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isRevAlert) {
                                    "Ketuk untuk melihat catatan Dinas dan mengajukan ulang."
                                } else {
                                    "Ketuk untuk meninjau & memverifikasi kiriman sekolah."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions strip
        item {
            SectionHeader(title = "Aksi Cepat", subtitle = "Kelola data, Excel, dan laporan PDF")
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    QuickActionTile(
                        icon = Icons.Outlined.Add,
                        label = "Tambah ATS",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = onAddStudent,
                        testTag = "dash_add_ats"
                    )
                }
                item {
                    QuickActionTile(
                        icon = Icons.Outlined.FileUpload,
                        label = "Impor Excel",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onImportExcel,
                        testTag = "dash_import_excel"
                    )
                }
                item {
                    QuickActionTile(
                        icon = Icons.Outlined.TableView,
                        label = "Ekspor Excel",
                        containerColor = StatusVerified.copy(alpha = 0.14f),
                        contentColor = StatusVerified,
                        onClick = onExportExcel,
                        testTag = "dash_export_excel"
                    )
                }
                item {
                    QuickActionTile(
                        icon = Icons.Outlined.PictureAsPdf,
                        label = "Laporan PDF",
                        containerColor = StatusRevision.copy(alpha = 0.12f),
                        contentColor = StatusRevision,
                        onClick = onExportPdf,
                        testTag = "dash_export_pdf"
                    )
                }
                item {
                    QuickActionTile(
                        icon = Icons.Outlined.FileDownload,
                        label = "Template",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onDownloadTemplate,
                        testTag = "dash_template_excel"
                    )
                }
            }
        }

        // Trend chart card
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
                        subtitle = "Tren per semester di Kota Pasuruan",
                        trailing = {
                            TextButton(onClick = onOpenArchive) {
                                Text("Detail Arsip")
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    SemesterTrendChart(points = trendPoints)
                }
            }
        }

        // Breakdown by Jenjang (SDN, SDS, SMPN, SMPS)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "Distribusi per Jenjang",
                        subtitle = "SD Negeri, SD Swasta, SMP Negeri & SMP Swasta"
                    )
                    Spacer(Modifier.height(14.dp))
                    val jenjangItems = SchoolCategory.entries.mapIndexed { idx, cat ->
                        BarDatum(
                            label = cat.label,
                            count = records.count { it.categoryEnum == cat },
                            color = jenjangPalette[idx % jenjangPalette.size]
                        )
                    }
                    HorizontalBreakdownChart(items = jenjangItems)
                }
            }
        }

        // Breakdown by 4 Kecamatan Kota Pasuruan
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "Sebaran 4 Kecamatan",
                        subtitle = "Mencakup 34 kelurahan Kota Pasuruan"
                    )
                    val kecColors = listOf(
                        MaterialTheme.colorScheme.primary,
                        StatusReturned,
                        AccentGold,
                        StatusVerified
                    )
                    val kecData = PasuruanRegions.kecamatanList.mapIndexed { i, kec ->
                        BarDatum(
                            label = kec,
                            count = records.count { it.kecamatan == kec },
                            color = kecColors[i % kecColors.size]
                        )
                    }
                    KecamatanColumnChart(items = kecData)
                }
            }
        }

        // Recent change history preview
        item {
            SectionHeader(
                title = "Aktivitas Terbaru",
                subtitle = "Riwayat perubahan & verifikasi",
                trailing = {
                    TextButton(onClick = onOpenHistory) {
                        Text("Semua")
                    }
                }
            )
        }
        if (auditLogs.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "Belum ada aktivitas tercatat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(auditLogs.take(4), key = { it.id.ifEmpty { it.hashCode().toString() } }) { log ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = log.actionEnum.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = formatTimestampId(log.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = log.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .width(108.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
