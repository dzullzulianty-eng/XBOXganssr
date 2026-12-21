package com.novaroot.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Page = Color(0xFF070B0A)
private val Panel = Color(0xFF151D1B)
private val PanelAlt = Color(0xFF101715)
private val Neon = Color(0xFF00E887)
private val Muted = Color(0xFF9EAAA6)
private val Line = Color(0xFF293A34)

private data class NovaTool(
    val icon: String,
    val title: String,
    val subtitle: String,
    val detail: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 11, 10)
        window.navigationBarColor = android.graphics.Color.rgb(7, 11, 10)
        setContent { NovaRootApp() }
    }
}

@Composable
private fun NovaRootApp() {
    var device by remember { mutableStateOf(DeviceSnapshot.empty()) }
    var loadingDevice by remember { mutableStateOf(true) }
    var deviceRefreshRequest by remember { mutableStateOf(0) }
    var deviceUpdatedAt by remember { mutableStateOf("") }
    var rootResult by remember { mutableStateOf(RootCheckResult.notChecked()) }
    var checking by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf("Beranda") }
    var dialogTitle by remember { mutableStateOf<String?>(null) }
    var dialogMessage by remember { mutableStateOf("") }

    LaunchedEffect(deviceRefreshRequest) {
        loadingDevice = true
        device = DeviceDiagnostics.readDeviceSnapshot()
        deviceUpdatedAt = DeviceDiagnostics.timestampNow()
        loadingDevice = false
    }

    val tools = listOf(
        NovaTool("⌕", "Root Checker", "Cek status root", "Pemeriksaan read-only: NovaRoot menjalankan su -c id dan melihat apakah uid=0 tersedia."),
        NovaTool("ϟ", "Root Installer", "Panduan Magisk", "Panduan pemasangan root akan disediakan setelah model perangkat dan firmware diverifikasi. Bootloader tidak dibuka otomatis."),
        NovaTool("⚙", "Superuser Manager", "Kelola izin root", "Pengelolaan izin membutuhkan root yang kompatibel. Bagian ini belum diaktifkan."),
        NovaTool("▣", "Boot Image Patcher", "Firmware Manager", "Pilih dan periksa file boot image secara read-only. Tahap ini belum melakukan patch atau flashing."),
        NovaTool("🔧", "Recovery Assistant", "Bantuan pemulihan", "Panduan pemulihan perangkat. NovaRoot belum melakukan flashing partisi."),
        NovaTool(">_", "Root Terminal", "Terminal terkontrol", "Terminal root belum diaktifkan. Jangan menjalankan perintah yang belum dipahami.")
    )

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Neon,
            onPrimary = Color(0xFF002B19),
            background = Page,
            surface = Panel,
            onSurface = Color.White,
            onSurfaceVariant = Muted
        )
    ) {
        Scaffold(
            containerColor = Page,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF0C1210), contentColor = Muted) {
                    listOf("Beranda" to "⌂", "Firmware" to "▣", "Log" to "≡", "Keamanan" to "◇", "Tentang" to "ⓘ").forEach { item ->
                        NavigationBarItem(
                            selected = selectedTab == item.first,
                            onClick = { selectedTab = item.first },
                            icon = { Text(item.second, fontSize = 21.sp) },
                            label = { Text(item.first, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Neon,
                                selectedTextColor = Neon,
                                indicatorColor = Color(0xFF123326),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { inset ->
            if (selectedTab == "Beranda") {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(inset)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Header()
                    HeroStatus(rootResult, checking) { checking = true }
                    DeviceCard(
                        device = device,
                        loading = loadingDevice,
                        updatedAt = deviceUpdatedAt,
                        onRefresh = { deviceRefreshRequest += 1 }
                    )
                    Text(
                        "FITUR NOVAROOT",
                        color = Neon,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    tools.chunked(2).forEach { rowTools ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowTools.forEach { tool ->
                                ToolCard(tool, Modifier.weight(1f)) {
                                    when (tool.title) {
                                        "Root Checker" -> checking = true
                                        "Boot Image Patcher" -> selectedTab = "Firmware"
                                        else -> {
                                            dialogTitle = tool.title
                                            dialogMessage = tool.detail
                                        }
                                    }
                                }
                            }
                            if (rowTools.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    SafetyTip {
                        dialogTitle = "Panduan keamanan"
                        dialogMessage = "Cadangkan data sebelum membuka bootloader. Proses unlock umumnya menghapus data. Gunakan hanya boot image yang cocok dengan model dan build perangkat."
                    }
                    Text(
                        "Firmware Manager dapat membaca dan memeriksa image. Patch, unlock bootloader, dan flashing belum aktif.",
                        color = Muted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            } else if (selectedTab == "Firmware") {
                FirmwareManagerScreen(Modifier.padding(inset))
            } else {
                SimpleTabPage(selectedTab) {
                    dialogTitle = "Informasi NovaRoot"
                    dialogMessage = "NovaRoot belum menjalankan operasi root atau flashing. Versi ini berfokus pada dashboard dan diagnosis read-only."
                }
            }
        }
    }

    LaunchedEffect(checking) {
        if (checking) {
            rootResult = DeviceDiagnostics.checkRootAccess()
            checking = false
        }
    }

    if (dialogTitle != null) {
        AlertDialog(
            onDismissRequest = { dialogTitle = null },
            containerColor = Panel,
            titleContentColor = Color.White,
            textContentColor = Muted,
            title = { Text(dialogTitle ?: "Informasi") },
            text = { Text(dialogMessage) },
            confirmButton = {
                Button(
                    onClick = { dialogTitle = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Neon)
                ) {
                    Text("Mengerti", color = Color(0xFF002B19))
                }
            }
        )
    }
}

@Composable
private fun Header() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("♛", color = Neon, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Nova", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                Text("Root", color = Neon, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text("ANDROID ROOT MANAGEMENT", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
        }
        Surface(
            shape = RoundedCornerShape(15.dp),
            color = Panel,
            border = androidx.compose.foundation.BorderStroke(1.dp, Line)
        ) {
            Text("⚙", fontSize = 24.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
        }
    }
}

@Composable
private fun HeroStatus(result: RootCheckResult, checking: Boolean, onCheck: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PanelAlt),
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF17533A)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFF10291E), Color(0xFF0D1512))))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.nova_mascot),
                contentDescription = "Maskot NovaRoot",
                contentScale = ContentScale.Crop,
                modifier = Modifier.weight(0.92f).height(170.dp).clip(RoundedCornerShape(16.dp))
            )
            Column(
                modifier = Modifier.weight(1.08f).padding(start = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF123D2B),
                    border = androidx.compose.foundation.BorderStroke(2.dp, Neon)
                ) {
                    Text("✓", color = Neon, fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 13.dp))
                }
                Text("STATUS AKSES ROOT", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center)
                Text(
                    if (checking) "Sedang diperiksa" else result.title,
                    color = if (result.hasRoot) Neon else Color(0xFFFFC857),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    if (checking) "Menjalankan pemeriksaan read-only..." else result.message,
                    color = Color.LightGray,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 14.sp
                )
                Button(
                    onClick = onCheck,
                    enabled = !checking,
                    colors = ButtonDefaults.buttonColors(containerColor = Neon, disabledContainerColor = Color(0xFF356B52)),
                    shape = RoundedCornerShape(30.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (checking) "Memeriksa..." else "Periksa Root", color = Color(0xFF002B19), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                if (result.checkedAt.isNotBlank()) {
                    Text("Diperiksa: ${result.checkedAt}", color = Muted, fontSize = 8.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun DeviceCard(
    device: DeviceSnapshot,
    loading: Boolean,
    updatedAt: String,
    onRefresh: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "▣  INFORMASI PERANGKAT",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !loading,
                    shape = RoundedCornerShape(24.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Neon),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 4.dp)
                ) {
                    Text(if (loading) "Memuat..." else "Perbarui", color = Neon, fontSize = 10.sp)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = Color(0xFF0B1310),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(width = 58.dp, height = 88.dp)
                ) {
                    Column(
                        Modifier.fillMaxSize()
                            .padding(5.dp)
                            .border(1.dp, Color(0xFF718A80), RoundedCornerShape(9.dp))
                            .background(Color(0xFF1B3C60), RoundedCornerShape(9.dp)),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("N", color = Color(0xFF91D5FF), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("DEVICE", color = Color.White, fontSize = 6.sp)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    InfoLine("Produsen", device.manufacturer)
                    InfoLine("Merek", device.brand)
                    InfoLine("Model", device.model)
                    InfoLine("Codename", device.device)
                    InfoLine("Android", "${device.android} (API ${device.sdk})")
                    InfoLine("SoC", device.soc)
                    InfoLine("ABI utama", device.abi)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DeviceState("Bootloader", device.bootloaderState, Modifier.weight(1f))
                DeviceState("Verified Boot", device.verifiedBootState, Modifier.weight(1f))
            }

            androidx.compose.material3.HorizontalDivider(color = Line)

            Text("DETAIL BUILD", color = Neon, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            InfoLine("Hardware", device.hardware)
            InfoLine("Board", device.board)
            InfoLine("Patch keamanan", device.securityPatch)
            InfoLine("Build ID", device.buildId)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Fingerprint", color = Muted, fontSize = 9.sp)
                Text(
                    device.fingerprint.ifBlank { "Tidak disediakan oleh sistem" },
                    color = Color.LightGray,
                    fontSize = 8.sp,
                    lineHeight = 11.sp
                )
            }
            Text(
                if (loading) "Sedang membaca data perangkat..." else "Data dibaca lokal dari Android • ${updatedAt.ifBlank { "Belum diperbarui" }}",
                color = Muted,
                fontSize = 9.sp,
                lineHeight = 13.sp
            )
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Muted, fontSize = 10.sp, modifier = Modifier.weight(0.8f))
        Text(value.ifBlank { "Tidak diketahui" }, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1.2f))
    }
}

@Composable
private fun DeviceState(title: String, state: String, modifier: Modifier = Modifier) {
    val stateColor = when {
        state == "Terbuka" || state.startsWith("Orange") -> Color(0xFFFFC857)
        state == "Terkunci" || state.startsWith("Green") -> Neon
        state.startsWith("Red") -> Color(0xFFFF6B6B)
        else -> Muted
    }
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF0C1411)).padding(10.dp)
    ) {
        Text(title, color = Muted, fontSize = 9.sp)
        Text(state, color = stateColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ToolCard(tool: NovaTool, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.height(126.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Surface(color = Color(0xFF123A2A), shape = CircleShape) {
                Text(tool.icon, color = Neon, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(tool.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 15.sp)
                Text(tool.subtitle, color = Muted, fontSize = 10.sp, lineHeight = 13.sp)
            }
        }
    }
}

@Composable
private fun SafetyTip(onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101E19)),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF254536)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("ⓘ", color = Neon, fontSize = 25.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Tips Penting", color = Neon, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Cadangkan data sebelum proses root atau unlock bootloader.", color = Color.White, fontSize = 10.sp, lineHeight = 14.sp)
            }
            OutlinedButton(
                onClick = onClick,
                shape = RoundedCornerShape(30.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Neon)
            ) {
                Text("Panduan", color = Neon, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun SimpleTabPage(title: String, onInfo: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(22.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("NovaRoot", color = Neon, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(
            "Bagian ini sedang disiapkan. Dashboard diagnosis tetap dapat digunakan dari tab Beranda.",
            color = Muted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(onClick = onInfo, colors = ButtonDefaults.buttonColors(containerColor = Neon)) {
            Text("Detail versi", color = Color(0xFF002B19))
        }
    }
}

