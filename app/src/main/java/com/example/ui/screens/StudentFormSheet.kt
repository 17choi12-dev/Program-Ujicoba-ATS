package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AtsRecord
import com.example.data.AtsStatus
import com.example.data.PasuruanRegions
import com.example.data.SchoolCategory
import com.example.data.UserProfile
import com.example.ui.components.DropdownSelectorField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentFormSheet(
    profile: UserProfile,
    editingRecord: AtsRecord?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (AtsRecord, String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val defaultCategory = remember(editingRecord, profile) {
        when {
            editingRecord != null -> editingRecord.categoryEnum
            profile.schoolCategory != "DINAS" -> SchoolCategory.fromRaw(profile.schoolCategory)
            else -> SchoolCategory.SD_NEGERI
        }
    }

    var studentName by remember { mutableStateOf(editingRecord?.studentName.orEmpty()) }
    var nisn by remember { mutableStateOf(editingRecord?.nisn.orEmpty()) }
    var gender by remember { mutableStateOf(editingRecord?.gender ?: "L") }
    var birthDate by remember { mutableStateOf(editingRecord?.birthDate.orEmpty()) }
    var parentName by remember { mutableStateOf(editingRecord?.parentName.orEmpty()) }
    var address by remember { mutableStateOf(editingRecord?.address.orEmpty()) }

    var schoolCategory by remember { mutableStateOf(defaultCategory) }
    var schoolName by remember {
        mutableStateOf(
            editingRecord?.schoolName
                ?: if (profile.isAdminDinas) "" else profile.schoolName
        )
    }
    var schoolNpsn by remember {
        mutableStateOf(
            editingRecord?.schoolNpsn
                ?: if (profile.isAdminDinas) "" else profile.schoolNpsn
        )
    }

    var kecamatan by remember {
        mutableStateOf(
            editingRecord?.kecamatan
                ?: if (!profile.isAdminDinas) profile.kecamatan else PasuruanRegions.kecamatanList.first()
        )
    }
    var kelurahan by remember {
        mutableStateOf(
            editingRecord?.kelurahan
                ?: if (!profile.isAdminDinas) profile.kelurahan else PasuruanRegions.kelurahanFor(kecamatan).first()
        )
    }

    var atsStatus by remember { mutableStateOf(editingRecord?.atsStatusEnum ?: AtsStatus.DROP_OUT) }
    var lastGrade by remember { mutableStateOf(editingRecord?.lastGrade ?: "Kelas 5 SD") }
    var reason by remember { mutableStateOf(editingRecord?.reason ?: PasuruanRegions.atsReasons.first()) }
    var semester by remember { mutableStateOf(editingRecord?.semester ?: PasuruanRegions.currentDefaultSemester) }
    var notes by remember { mutableStateOf(editingRecord?.notes.orEmpty()) }
    var localError by remember { mutableStateOf<String?>(null) }

    val kelurahanOptions = remember(kecamatan) { PasuruanRegions.kelurahanFor(kecamatan) }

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
            Text(
                text = if (editingRecord == null) "Tambah Data Siswa ATS" else "Edit Data Siswa ATS",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (editingRecord == null) {
                    "Data akan masuk antrian verifikasi Dinas Pendidikan Kota Pasuruan."
                } else {
                    "Perubahan otomatis tercatat di riwayat perubahan (audit trail)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = studentName,
                onValueChange = { studentName = it; localError = null },
                label = { Text("Nama Lengkap Siswa *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("form_student_name")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nisn,
                    onValueChange = { nisn = it.filter { ch -> ch.isDigit() }.take(15); localError = null },
                    label = { Text("NISN *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("form_nisn")
                )
                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it.take(20) },
                    label = { Text("Tgl Lahir") },
                    placeholder = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = gender == "L",
                    onClick = { gender = "L" },
                    label = { Text("Laki-laki (L)") }
                )
                FilterChip(
                    selected = gender == "P",
                    onClick = { gender = "P" },
                    label = { Text("Perempuan (P)") }
                )
            }

            OutlinedTextField(
                value = parentName,
                onValueChange = { parentName = it; localError = null },
                label = { Text("Nama Orang Tua / Wali *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it.take(240) },
                label = { Text("Alamat Lengkap (Jalan / RT / RW)") },
                modifier = Modifier.fillMaxWidth()
            )

            DropdownSelectorField(
                label = "Kecamatan Kota Pasuruan",
                selectedValue = kecamatan,
                options = PasuruanRegions.kecamatanList,
                onSelected = { newKec ->
                    kecamatan = newKec
                    kelurahan = PasuruanRegions.kelurahanFor(newKec).first()
                }
            )

            DropdownSelectorField(
                label = "Kelurahan (34 Kelurahan)",
                selectedValue = kelurahan,
                options = kelurahanOptions,
                onSelected = { kelurahan = it }
            )

            DropdownSelectorField(
                label = "Jenjang Sekolah",
                selectedValue = schoolCategory.label,
                options = SchoolCategory.entries.map { it.label },
                onSelected = { lbl ->
                    schoolCategory = SchoolCategory.entries.first { it.label == lbl }
                },
                enabled = profile.isAdminDinas
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = schoolName,
                    onValueChange = { schoolName = it; localError = null },
                    label = { Text("Nama Sekolah *") },
                    singleLine = true,
                    enabled = profile.isAdminDinas || editingRecord == null,
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = schoolNpsn,
                    onValueChange = { schoolNpsn = it.filter { ch -> ch.isDigit() }.take(12) },
                    label = { Text("NPSN *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    enabled = profile.isAdminDinas || editingRecord == null,
                    modifier = Modifier.weight(0.9f)
                )
            }

            DropdownSelectorField(
                label = "Status ATS",
                selectedValue = atsStatus.label,
                options = AtsStatus.entries.map { it.label },
                onSelected = { lbl ->
                    atsStatus = AtsStatus.entries.first { it.label == lbl }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DropdownSelectorField(
                    label = "Kelas Terakhir",
                    selectedValue = lastGrade,
                    options = PasuruanRegions.gradeOptions,
                    onSelected = { lastGrade = it },
                    modifier = Modifier.weight(1f)
                )
                DropdownSelectorField(
                    label = "Penyebab Utama",
                    selectedValue = reason,
                    options = PasuruanRegions.atsReasons,
                    onSelected = { reason = it },
                    modifier = Modifier.weight(1f)
                )
            }

            DropdownSelectorField(
                label = "Semester Pendataan",
                selectedValue = semester,
                options = PasuruanRegions.defaultSemesters,
                onSelected = { semester = it }
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(500) },
                label = { Text("Catatan Tindak Lanjut (Opsional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (localError != null) {
                Text(
                    text = localError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        when {
                            studentName.trim().length < 2 -> localError = "Nama siswa minimal 2 karakter."
                            nisn.trim().length < 4 -> localError = "NISN minimal 4 digit."
                            parentName.trim().isEmpty() -> localError = "Nama orang tua/wali wajib diisi."
                            schoolName.trim().isEmpty() -> localError = "Nama sekolah wajib diisi."
                            schoolNpsn.trim().isEmpty() -> localError = "NPSN sekolah wajib diisi."
                            else -> {
                                val updated = (editingRecord ?: AtsRecord()).copy(
                                    studentName = studentName.trim(),
                                    studentNameLower = studentName.trim().lowercase(),
                                    nisn = nisn.trim(),
                                    gender = gender,
                                    birthDate = birthDate.trim(),
                                    parentName = parentName.trim(),
                                    address = address.trim(),
                                    schoolCategory = schoolCategory.name,
                                    schoolName = schoolName.trim(),
                                    schoolNpsn = schoolNpsn.trim(),
                                    kecamatan = kecamatan,
                                    kelurahan = kelurahan,
                                    atsStatus = atsStatus.name,
                                    lastGrade = lastGrade,
                                    reason = reason,
                                    semester = semester,
                                    notes = notes.trim().takeIf { it.isNotEmpty() }
                                )
                                onSave(updated, editingRecord?.id)
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("form_save_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (editingRecord == null) "Simpan Data" else "Simpan Perubahan")
                }
            }
        }
    }
}
