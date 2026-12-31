package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AtsRecord
import com.example.data.UserProfile
import com.example.data.VerificationStatus
import com.example.ui.components.AtsStatusBadge
import com.example.ui.components.SchoolCategoryPill
import com.example.ui.components.VerificationBadge
import com.example.ui.components.formatTimestampId
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusRevision
import com.example.ui.theme.StatusVerified

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailSheet(
    record: AtsRecord,
    profile: UserProfile,
    maskNisn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onVerify: (VerificationStatus, String) -> Unit,
    onToggleArchive: (Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var verifierNote by remember(record.id) { mutableStateOf(record.verificationNote.orEmpty()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val canEdit = profile.isAdminDinas || !record.archived
    val canDelete = profile.isAdminDinas || (!record.archived && record.verificationEnum != VerificationStatus.VERIFIED)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.studentName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "NISN: ${record.maskedNisn(maskNisn)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                VerificationBadge(status = record.verificationEnum)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AtsStatusBadge(status = record.atsStatusEnum)
                SchoolCategoryPill(category = record.categoryEnum)
                if (record.archived) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Diarsipkan",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (!record.verificationNote.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (record.verificationEnum == VerificationStatus.REVISION_NEEDED) {
                        StatusRevision.copy(alpha = 0.1f)
                    } else {
                        StatusVerified.copy(alpha = 0.1f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (record.verificationEnum == VerificationStatus.REVISION_NEEDED) {
                            StatusRevision.copy(alpha = 0.3f)
                        } else {
                            StatusVerified.copy(alpha = 0.3f)
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Catatan Verifikator Dinas",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = record.verificationNote.orEmpty(),
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (!record.verifiedByEmail.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Oleh: ${record.verifiedByEmail} • ${formatTimestampId(record.verifiedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailRow("Jenis Kelamin", if (record.gender == "P") "Perempuan" else "Laki-laki")
                    DetailRow("Tanggal Lahir", record.birthDate.ifBlank { "-" })
                    DetailRow("Orang Tua / Wali", record.parentName.ifBlank { "-" })
                    DetailRow("Alamat", record.address.ifBlank { "-" })
                    DetailRow("Wilayah", "Kec. ${record.kecamatan}, Kel. ${record.kelurahan}")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DetailRow("Sekolah", "${record.schoolName} (NPSN ${record.schoolNpsn})")
                    DetailRow("Kelas Terakhir", record.lastGrade.ifBlank { "-" })
                    DetailRow("Faktor Penyebab", record.reason.ifBlank { "-" })
                    DetailRow("Semester", record.semester)
                    if (!record.notes.isNullOrBlank()) {
                        DetailRow("Catatan Tindak Lanjut", record.notes.orEmpty())
                    }
                    DetailRow("Terakhir Diperbarui", formatTimestampId(record.updatedAt ?: record.createdAt))
                }
            }

            // Dinas Pendidikan Verification Panel
            if (profile.isAdminDinas) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Panel Verifikasi Dinas Pendidikan",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedTextField(
                            value = verifierNote,
                            onValueChange = { verifierNote = it.take(400) },
                            label = { Text("Catatan Verifikasi / Alasan Perbaikan") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onVerify(VerificationStatus.VERIFIED, verifierNote) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = StatusVerified),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("detail_verify_approve")
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Setujui")
                            }
                            OutlinedButton(
                                onClick = { onVerify(VerificationStatus.REVISION_NEEDED, verifierNote) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRevision),
                                border = BorderStroke(1.dp, StatusRevision),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("detail_verify_revision")
                            ) {
                                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Perlu Revisi")
                            }
                        }
                        OutlinedButton(
                            onClick = { onToggleArchive(!record.archived) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(
                                if (record.archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (record.archived) "Buka Arsip Data" else "Arsipkan Data")
                        }
                    }
                }
            }

            // Action row (Edit / Delete)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (canEdit) {
                    Button(
                        onClick = onEdit,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_edit_button")
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (!profile.isAdminDinas && record.verificationEnum == VerificationStatus.REVISION_NEEDED) {
                                "Perbaiki & Ajukan"
                            } else {
                                "Edit Data"
                            }
                        )
                    }
                }
                if (canDelete) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(0.75f)
                            .height(48.dp)
                            .testTag("detail_delete_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hapus")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Data Siswa?") },
            text = {
                Text("Data ${record.studentName} (NISN ${record.nisn}) akan dihapus dan tercatat dalam riwayat perubahan.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Ya, Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f)
        )
    }
}
