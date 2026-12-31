package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.PasuruanRegions
import com.example.data.SchoolCategory
import com.example.ui.components.DropdownSelectorField

@Composable
fun SchoolRegistrationScreen(
    email: String,
    initialDisplayName: String,
    isBusy: Boolean,
    onSubmit: (
        displayName: String,
        schoolName: String,
        schoolNpsn: String,
        schoolCategory: SchoolCategory,
        kecamatan: String,
        kelurahan: String,
        phone: String
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var displayName by remember { mutableStateOf(initialDisplayName) }
    var schoolName by remember { mutableStateOf("") }
    var schoolNpsn by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SchoolCategory.SD_NEGERI) }
    var selectedKecamatan by remember { mutableStateOf(PasuruanRegions.kecamatanList.first()) }
    var selectedKelurahan by remember {
        mutableStateOf(PasuruanRegions.kelurahanFor(PasuruanRegions.kecamatanList.first()).first())
    }
    var phone by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val kelurahanOptions = remember(selectedKecamatan) {
        PasuruanRegions.kelurahanFor(selectedKecamatan)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Registrasi Akun Sekolah",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Lengkapi identitas sekolah di Kota Pasuruan agar data ATS terpisah aman per satuan pendidikan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    DropdownSelectorField(
                        label = "Jenjang & Status Sekolah",
                        selectedValue = selectedCategory.label,
                        options = SchoolCategory.entries.map { it.label },
                        onSelected = { label ->
                            selectedCategory = SchoolCategory.entries.first { it.label == label }
                        }
                    )

                    OutlinedTextField(
                        value = schoolName,
                        onValueChange = { schoolName = it; localError = null },
                        label = { Text("Nama Sekolah *") },
                        placeholder = { Text("Contoh: SDN Pekuncen 1") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_school_name_input")
                    )

                    OutlinedTextField(
                        value = schoolNpsn,
                        onValueChange = { schoolNpsn = it.filter { ch -> ch.isDigit() }.take(12); localError = null },
                        label = { Text("NPSN Sekolah *") },
                        placeholder = { Text("Contoh: 20535501") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_npsn_input")
                    )

                    DropdownSelectorField(
                        label = "Kecamatan (Kota Pasuruan)",
                        selectedValue = selectedKecamatan,
                        options = PasuruanRegions.kecamatanList,
                        onSelected = { kec ->
                            selectedKecamatan = kec
                            selectedKelurahan = PasuruanRegions.kelurahanFor(kec).first()
                        }
                    )

                    DropdownSelectorField(
                        label = "Kelurahan",
                        selectedValue = selectedKelurahan,
                        options = kelurahanOptions,
                        onSelected = { selectedKelurahan = it }
                    )

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Nama Operator Sekolah *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.take(20) },
                        label = { Text("No. WhatsApp / Telepon (Opsional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (localError != null) {
                        Text(
                            text = localError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Button(
                onClick = {
                    when {
                        schoolName.trim().length < 3 -> localError = "Nama sekolah minimal 3 karakter."
                        schoolNpsn.trim().length < 4 -> localError = "NPSN minimal 4 digit."
                        displayName.trim().isEmpty() -> localError = "Nama operator sekolah wajib diisi."
                        else -> onSubmit(
                            displayName,
                            schoolName,
                            schoolNpsn,
                            selectedCategory,
                            selectedKecamatan,
                            selectedKelurahan,
                            phone
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("reg_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Simpan & Masuk ke Dashboard")
            }

            OutlinedButton(
                onClick = onSignOut,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ganti Akun Google")
            }
        }
    }
}
