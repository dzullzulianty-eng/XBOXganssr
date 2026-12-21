package com.novaroot.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale

private val FirmwarePage = Color(0xFF070B0A)
private val FirmwarePanel = Color(0xFF151D1B)
private val FirmwareGreen = Color(0xFF00E887)
private val FirmwareMuted = Color(0xFF9EAAA6)
private val FirmwareLine = Color(0xFF293A34)

@Composable
fun FirmwareManagerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var importing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<FirmwareImportResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            importing = true
            result = null
            errorMessage = null
            scope.launch {
                try {
                    result = FirmwareImporter.importImage(context.applicationContext, uri)
                } catch (error: Exception) {
                    errorMessage = error.message?.take(220)
                        ?: "Gagal membaca file yang dipilih."
                } finally {
                    importing = false
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FirmwarePage)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("NOVAROOT / FIRMWARE", color = FirmwareGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text("Firmware Manager", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Pemeriksaan image secara lokal sebelum tahap integrasi patch.",
                color = FirmwareMuted,
                fontSize = 12.sp
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF18251F)),
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF31533F))
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("MODE AMAN • READ-ONLY", color = FirmwareGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Pilih file image dari penyimpanan atau penyedia dokumen Android. NovaRoot membaca file, menghitung SHA-256, dan menyimpan salinan privat hanya bila format dasarnya dikenali.",
                    color = Color.White,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                Text(
                    "File asli tidak diubah. Batas impor tahap ini: 1 GiB. Tidak ada unlock bootloader, patch, atau flashing.",
                    color = FirmwareMuted,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
        }

        Button(
            onClick = { documentPicker.launch(arrayOf("*/*")) },
            enabled = !importing,
            colors = ButtonDefaults.buttonColors(containerColor = FirmwareGreen),
            shape = RoundedCornerShape(30.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (importing) "Memeriksa file..." else "Pilih file firmware / image", color = Color(0xFF002B19), fontWeight = FontWeight.Bold)
        }

        if (importing) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = FirmwareGreen,
                    trackColor = FirmwarePanel
                )
                Text("Membaca file secara bertahap dan menghitung checksum...", color = FirmwareMuted, fontSize = 10.sp)
            }
        }

        errorMessage?.let { message ->
            ResultCard(title = "File tidak dapat diproses", status = "Gagal membaca", statusColor = Color(0xFFFF7777)) {
                Text(message, color = Color.White, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }

        result?.let { item ->
            ResultCard(
                title = item.sourceName,
                status = if (item.inspection.accepted) "Format dikenali" else "Ditolak",
                statusColor = if (item.inspection.accepted) FirmwareGreen else Color(0xFFFF7777)
            ) {
                FirmwareInfo("Kandidat partisi", item.inspection.partition.displayName)
                FirmwareInfo("Format", item.inspection.formatName)
                FirmwareInfo("Versi header", item.inspection.headerVersion?.toString() ?: "Tidak diketahui")
                FirmwareInfo("Ukuran", formatFirmwareSize(item.sizeBytes))
                FirmwareInfo("MIME", item.mimeType)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("SHA-256", color = FirmwareMuted, fontSize = 9.sp)
                    Text(item.sha256, color = Color.White, fontSize = 9.sp, lineHeight = 13.sp)
                }
                Text(
                    item.inspection.message,
                    color = Color.White,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                if (item.storedPrivately) {
                    Surface(
                        color = Color(0xFF0D2D20),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Salinan privat berhasil disimpan", color = FirmwareGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(item.privateCopyName.orEmpty(), color = Color.White, fontSize = 9.sp)
                        }
                    }
                } else {
                    Text(
                        "File tidak disimpan karena validasi format dasar gagal.",
                        color = Color(0xFFFF9A9A),
                        fontSize = 10.sp
                    )
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = FirmwarePanel),
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, FirmwareLine)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("BATAS VALIDASI TAHAP 3", color = FirmwareGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Pemeriksaan magic dan header hanya mengenali format dasar. Data model, fingerprint, dan build perangkat tidak selalu tersimpan pada header boot image, sehingga kecocokan image dengan HP belum dapat dipastikan pada tahap ini.",
                    color = Color.White,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                Text(
                    "Jangan gunakan file hasil impor untuk flashing. Tahap ini belum membaca atau menulis partisi perangkat.",
                    color = FirmwareMuted,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
        }

        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun ResultCard(
    title: String,
    status: String,
    statusColor: Color,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = FirmwarePanel),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, FirmwareLine)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(status, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun FirmwareInfo(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(label, color = FirmwareMuted, fontSize = 10.sp, modifier = Modifier.weight(0.8f))
        Text(value, color = Color.White, fontSize = 10.sp, modifier = Modifier.weight(1.2f))
    }
}

private fun formatFirmwareSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KiB", "MiB", "GiB")
    var size = bytes.toDouble()
    var unit = -1
    while (size >= 1024.0 && unit < units.lastIndex) {
        size /= 1024.0
        unit++
    }
    return String.format(Locale.ROOT, "%.2f %s", size, units[unit])
}
