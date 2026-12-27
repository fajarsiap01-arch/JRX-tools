package com.jrx.optimizer

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.os.Handler
import android.os.Looper
import rikka.shizuku.Shizuku
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val Black = Color(0xFF08080C)
private val Panel = Color(0xFF19191F)
private val Red = Color(0xFFFF1025)
private val DeepRed = Color(0xFF650D18)
private val Muted = Color(0xFF9696A3)
private val Green = Color(0xFF38E65A)

class MainActivity : ComponentActivity() {
    private var shizukuRefresh: (() -> Unit)? = null
    private val shizukuRequestCode = 7102
    private val binderReceived = Shizuku.OnBinderReceivedListener { shizukuRefresh?.invoke() }
    private val binderDead = Shizuku.OnBinderDeadListener { shizukuRefresh?.invoke() }

    override fun onStart() {
        super.onStart()
        Shizuku.addBinderReceivedListenerSticky(binderReceived, Handler(Looper.getMainLooper()))
        Shizuku.addBinderDeadListener(binderDead)
    }

    override fun onStop() {
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeBinderDeadListener(binderDead)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        shizukuRefresh?.invoke()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == shizukuRequestCode) shizukuRefresh?.invoke()
    }

    private fun requestShizukuAccess() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, "Jalankan aplikasi Shizuku dan aktifkan servicenya.", Toast.LENGTH_LONG).show()
            return
        }
        if (Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Izin Shizuku sudah aktif.", Toast.LENGTH_SHORT).show()
        } else {
            Shizuku.requestPermission(shizukuRequestCode)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("jrx", Context.MODE_PRIVATE)
        setContent {
            var loggedIn by remember { mutableStateOf(prefs.getBoolean("login", false)) }
            var shizukuReady by remember { mutableStateOf(false) }
            shizukuRefresh = {
                shizukuReady = try {
                    Shizuku.pingBinder() && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
                } catch (_: Exception) { false }
            }
            MaterialTheme(colorScheme = darkColorScheme(
                background = Black, surface = Panel, primary = Red,
                onBackground = Color.White, onSurface = Color.White
            )) {
                if (loggedIn) {
                    JrxDashboard(
                        context = this,
                        shizukuReady = shizukuReady,
                        onRequestShizuku = { requestShizukuAccess() },
                        onLogout = {
                            prefs.edit().putBoolean("login", false).apply()
                            loggedIn = false
                        }
                    )
                } else {
                    LoginScreen { key ->
                        if (key.trim().equals("JRX", ignoreCase = true)) {
                            prefs.edit().putBoolean("login", true).apply()
                            loggedIn = true
                        } else {
                            Toast.makeText(this, "Key salah. Gunakan KEY:JRX", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginScreen(onLogin: (String) -> Unit) {
    var key by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(
        Brush.verticalGradient(listOf(Color(0xFF26060B), Black, Color(0xFF10090D)))
    )) {
        Column(
            Modifier.fillMaxWidth().align(Alignment.Center).padding(25.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("JRX", color = Color.White, fontSize = 62.sp, fontWeight = FontWeight.Black)
            Text("SYSTEM OPTIMIZER", color = Red, fontSize = 14.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(34.dp))
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(25.dp)).padding(22.dp)) {
                Text("KEY LICENSE", color = Muted, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(13.dp))
                OutlinedTextField(
                    value = key, onValueChange = { key = it }, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Masukkan KEY:JRX") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Red, unfocusedBorderColor = Color.DarkGray,
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White
                    )
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { onLogin(key) }, modifier = Modifier.fillMaxWidth().height(58.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Red),
                    shape = RoundedCornerShape(15.dp)
                ) { Text("MASUK  »", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }
                Spacer(Modifier.height(12.dp))
                Text("DEMO LICENSE  •  KEY:JRX", color = Muted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(20.dp))
            Text("JRX GAMING TOOLKIT", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
        }
    }
}

@Composable
private fun JrxDashboard(context: Context, shizukuReady: Boolean, onRequestShizuku: () -> Unit, onLogout: () -> Unit) {
    var page by remember { mutableStateOf("Home") }
    var drag by remember { mutableFloatStateOf(100f) }
    val profilePrefs = remember(context) { context.getSharedPreferences("jrx_drag_profile", Context.MODE_PRIVATE) }
    var dragMode by remember { mutableStateOf(profilePrefs.getString("mode", "Normal") ?: "Normal") }
    var dragX by remember { mutableFloatStateOf(profilePrefs.getFloat("x", 100f)) }
    var dragY by remember { mutableFloatStateOf(profilePrefs.getFloat("y", 100f)) }
    var general by remember { mutableFloatStateOf(95f) }
    var redDot by remember { mutableFloatStateOf(90f) }
    var scope by remember { mutableFloatStateOf(85f) }
    var touch by remember { mutableFloatStateOf(80f) }
    var dpi by remember { mutableFloatStateOf(420f) }
    var resolution by remember { mutableStateOf("Default") }
    var graphics by remember { mutableStateOf("Smooth") }
    var game by remember { mutableStateOf("Free Fire") }
    var cleanDone by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Black)) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 22.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("JRX", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black)
                        Text("System Optimizer", color = Muted, fontSize = 14.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("JRX GAMING", color = Red, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text("VERSION 1.0", color = Muted, fontSize = 9.sp)
                    }
                }
            }
            if (page == "Home") {
                item {
                    ModuleCard("Shizuku Bridge", if (shizukuReady) "Connected • permission granted" else "Required for privileged Android operations") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Circle, null, tint = if (shizukuReady) Green else Red, modifier = Modifier.size(9.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (shizukuReady) "SHIZUKU READY" else "SHIZUKU NOT CONNECTED", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onRequestShizuku, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF17171B))) {
                            Text(if (shizukuReady) "CHECK CONNECTION" else "CONNECT SHIZUKU")
                        }
                        Text("Install Shizuku separately, start its service (wireless debugging or root), then grant JRX permission. X/Y drag factors remain tuning profiles; Shizuku cannot create native per-axis Free Fire sensitivity controls.", color = Color.White, fontSize = 10.sp)
                    }
                }
                item {
                    Column(Modifier.fillMaxWidth().background(
                        Brush.horizontalGradient(listOf(Red, DeepRed, Panel)), RoundedCornerShape(22.dp)
                    ).padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Circle, null, tint = Green, modifier = Modifier.size(9.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("ENGINE READY", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { launchGame(context) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF101014)),
                            shape = RoundedCornerShape(28.dp)
                        ) {
                            Text("LAUNCHER  •  $game", modifier = Modifier.weight(1f), color = Color.White)
                            Icon(Icons.Default.PlayArrow, null, tint = Red)
                        }
                    }
                }
                item { SectionTitle("Device Manager") }
                item {
                    val s = readStats(context)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("Battery", "${s.first}%", "Battery level", Modifier.weight(1f))
                        StatCard("RAM", "${s.second}%", "Memory used", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("Storage", "${s.third}%", "Storage used", Modifier.weight(1f))
                        StatCard("CPU", "${Runtime.getRuntime().availableProcessors()} Core", "Detected cores", Modifier.weight(1f))
                    }
                }
                item { SectionTitle("Modules") }
                item {
                    ModuleCard("Easy Drag • X/Y Control", "5 mode sensitivitas relatif") {
                        val modes = listOf(Triple("Normal", 100f, 100f), Triple("Medium", 108f, 112f), Triple("High", 122f, 130f), Triple("Ultra", 142f, 152f), Triple("Max", 160f, 170f))
                        modes.forEach { m ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp).background(if (dragMode == m.first) Color(0xFF230B10) else Color(0xFF790B18), RoundedCornerShape(10.dp)).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).padding(7.dp)) {
                                    Text(m.first, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("X ${m.second.toInt()}%  •  Y ${m.third.toInt()}%", color = Color.White.copy(alpha = .8f), fontSize = 10.sp)
                                }
                                RadioButton(selected = dragMode == m.first, onClick = { dragMode = m.first; dragX = m.second; dragY = m.third }, colors = RadioButtonDefaults.colors(selectedColor = Color.White))
                            }
                        }
                        SliderLine("X • Horizontal", dragX, 50f, 200f) { dragX = it; dragMode = "Custom" }
                        SliderLine("Y • Vertical", dragY, 50f, 200f) { dragY = it; dragMode = "Custom" }
                        SliderLine("General (in-game reference)", general) { general = it }
                        SliderLine("Red Dot (in-game reference)", redDot) { redDot = it }
                        SliderLine("2x Scope (in-game reference)", scope) { scope = it }
                        Button(onClick = {
                            profilePrefs.edit().putString("mode", dragMode).putFloat("x", dragX).putFloat("y", dragY).apply()
                            Toast.makeText(context, "Profil $dragMode tersimpan. Terapkan nilai sensitivitas secara manual di Free Fire.", Toast.LENGTH_LONG).show()
                        }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF17171B))) { Text("APPLY PROFILE") }
                        OutlinedButton(onClick = {
                            dragMode = "Normal"; dragX = 100f; dragY = 100f
                            profilePrefs.edit().putString("mode", "Normal").putFloat("x", 100f).putFloat("y", 100f).apply()
                        }) { Text("RESET X/Y", color = Color.White) }
                        Text("Mode $dragMode • X ${dragX.roundToInt()}% • Y ${dragY.roundToInt()}%. Faktor tersimpan sebagai profil JRX; Free Fire tidak menyediakan API publik untuk mengubah sumbu X/Y internal. Shizuku tidak mengubah batasan tersebut.", color = Color.White, fontSize = 10.sp)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ModuleCard("Display", "Resolusi & DPI", modifier = Modifier.weight(1f)) {
                            Text("Preset: $resolution", color = Color.White, fontSize = 12.sp)
                            Text("DPI rekomendasi: ${dpi.roundToInt()}", color = Color.White, fontSize = 12.sp)
                            Button(onClick = { page = "Display" }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF17171B))) { Text("BUKA") }
                        }
                        ModuleCard("Touch Config", "Respons sentuhan", modifier = Modifier.weight(1f)) {
                            Text("Touch: ${touch.roundToInt()}%", color = Color.White, fontSize = 12.sp)
                            Button(onClick = { page = "Touch Config" }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF17171B))) { Text("BUKA") }
                        }
                    }
                }
                item {
                    ModuleCard("Tweaks", "Pengaturan performa yang aman") {
                        listOf("Performance", "Aim Sensitivity", "Graphics", "Boost Profile").forEach {
                            MiniStatus(it, "Ready")
                        }
                        Button(onClick = { page = "Tweaks" }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF17171B))) { Text("ATUR TWEAKS") }
                    }
                }
                item {
                    ModuleCard("Assistant", "JRX Gaming Assistant") {
                        Text("Preset ringan untuk Free Fire dan Minecraft.", color = Color.White, fontSize = 12.sp)
                        Button(onClick = { page = "Graphics" }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF17171B))) { Text("GRAPHICS PRESET") }
                    }
                }
            } else {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { page = "Home" }) { Icon(Icons.Default.ArrowBack, null, tint = Color.White) }
                        Column {
                            Text(page, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            Text("JRX System Optimizer", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
                when (page) {
                    "Touch Config" -> item {
                        ModuleCard("Touch Config", "Atur rekomendasi respons dan kontrol") {
                            listOf("Tracking", "Sensi High", "Anti Delay", "Flicking Profile", "Drag Precision").forEach { MiniStatus(it, "Ready") }
                            SliderLine("Touch Response", touch) { touch = it }
                            SliderLine("X • Horizontal", dragX, 50f, 200f) { dragX = it; dragMode = "Custom" }
                            SliderLine("Y • Vertical", dragY, 50f, 200f) { dragY = it; dragMode = "Custom" }
                            Text("Nilai ini adalah preset panduan. Android tidak menyediakan API umum untuk memaksa touch sampling rate aplikasi lain.", color = Muted, fontSize = 11.sp)
                        }
                    }
                    "Display" -> item {
                        ModuleCard("Display Configuration", "Pilihan aman untuk tampilan") {
                            Text("Preset resolusi", color = Color.White, fontWeight = FontWeight.Bold)
                            listOf("Default", "Low-load recommendation", "Balanced").forEach {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = resolution == it, onClick = { resolution = it }, colors = RadioButtonDefaults.colors(selectedColor = Red))
                                    Text(it, color = Color.White, fontSize = 12.sp)
                                }
                            }
                            SliderLine("DPI recommendation", dpi, 320f, 560f) { dpi = it }
                            Text("DPI ${dpi.roundToInt()} hanya rekomendasi. Tombol Terapkan tidak mengubah pengaturan sistem secara diam-diam.", color = Muted, fontSize = 11.sp)
                        }
                    }
                    "Tweaks" -> item {
                        ModuleCard("Tweaks", "Profil optimasi tanpa modifikasi game") {
                            listOf("Performance", "Aim Sensitivity", "Graphics", "Boost Profile", "Smart Tracking").forEach { MiniStatus(it, "Ready") }
                            Text("Tutup aplikasi latar secara manual dan gunakan mode performa bawaan perangkat bila tersedia.", color = Muted, fontSize = 12.sp)
                        }
                    }
                    "Graphics" -> item {
                        ModuleCard("Game Graphics", "Preset untuk Free Fire dan Minecraft") {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Free Fire", "Minecraft").forEach {
                                    FilterChip(selected = game == it, onClick = { game = it }, label = { Text(it, fontSize = 11.sp) })
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            listOf("Low", "Smooth", "Balanced", "HD").forEach {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = graphics == it, onClick = { graphics = it }, colors = RadioButtonDefaults.colors(selectedColor = Red))
                                    Text(it, color = Color.White)
                                }
                            }
                            Text(
                                if (game == "Minecraft") "Rekomendasi: texture pack 8x–16x dari sumber tepercaya, render distance rendah, matikan efek berat."
                                else "Rekomendasi: Graphics Smooth, High FPS sesuai kemampuan perangkat, shadow off bila tersedia.",
                                color = Muted, fontSize = 12.sp
                            )
                            Button(onClick = { Toast.makeText(context, "Preset disimpan di sesi JRX.", Toast.LENGTH_SHORT).show() }, colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text("SIMPAN PRESET") }
                        }
                    }
                    "Kernel Matrix" -> item {
                        ModuleCard("Kernel Matrix", "Informasi sistem • read-only") {
                            Text("SYSTEM STATUS", color = Green, fontWeight = FontWeight.Bold)
                            Text("Kernel: ${System.getProperty("os.version") ?: "Tidak tersedia"}", color = Color.White, fontSize = 12.sp)
                            Text("Android: ${android.os.Build.VERSION.RELEASE}", color = Color.White, fontSize = 12.sp)
                            Text("ABI: ${android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown"}", color = Color.White, fontSize = 12.sp)
                            Text("JRX tidak melakukan kernel patch, root, atau injeksi proses.", color = Muted, fontSize = 11.sp)
                        }
                    }
                    "System Clean" -> item {
                        ModuleCard("System Clean", "Pemeriksaan ringan tanpa menghapus data") {
                            Text(if (cleanDone) "Pemeriksaan selesai. Tidak ada file pribadi yang dihapus." else "Jalankan pemeriksaan informasi penyimpanan perangkat.")
                            Button(onClick = { cleanDone = true }, colors = ButtonDefaults.buttonColors(containerColor = Red)) {
                                Icon(Icons.Default.CleaningServices, null); Spacer(Modifier.width(8.dp)); Text("CHECK STORAGE")
                            }
                        }
                    }
                    "Settings" -> item {
                        ModuleCard("Settings", "JRX application") {
                            Text("JRX Gaming Optimizer v1.0\nDemo key: KEY:JRX", color = Muted)
                            Button(onClick = onLogout, colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text("LOGOUT") }
                        }
                    }
                }
            }
        }
        NavigationBar(containerColor = Panel, contentColor = Color.White) {
            NavigationBarItem(
                selected = page == "Home", onClick = { page = "Home" },
                icon = { Icon(Icons.Default.GridView, null) }, label = { Text("Fitur") },
                colors = navColors()
            )
            NavigationBarItem(
                selected = page == "Settings", onClick = { page = "Settings" },
                icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Setting") },
                colors = navColors()
            )
            NavigationBarItem(
                selected = page == "Kernel Matrix", onClick = { page = "Kernel Matrix" },
                icon = { Icon(Icons.Default.Memory, null) }, label = { Text("System") },
                colors = navColors()
            )
        }
    }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = Red, selectedTextColor = Red,
    indicatorColor = Color(0xFF351016), unselectedIconColor = Muted
)

private fun launchGame(context: Context) {
    val packages = listOf("com.dts.freefireth", "com.dts.freefiremax")
    val intent = packages.firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }
    if (intent != null) context.startActivity(intent)
    else Toast.makeText(context, "Free Fire / Free Fire MAX belum terpasang.", Toast.LENGTH_LONG).show()
}

private fun readStats(context: Context): Triple<Int, Int, Int> {
    return try {
        val batteryIntent = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val battery = if (scale > 0) level * 100 / scale else 0
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)
        val ram = if (memory.totalMem > 0) ((memory.totalMem - memory.availMem) * 100 / memory.totalMem).toInt() else 0
        val stat = StatFs(Environment.getDataDirectory().path)
        val storage = if (stat.totalBytes > 0) ((stat.totalBytes - stat.availableBytes) * 100 / stat.totalBytes).toInt() else 0
        Triple(battery.coerceIn(0, 100), ram.coerceIn(0, 100), storage.coerceIn(0, 100))
    } catch (_: Exception) { Triple(0, 0, 0) }
}

@Composable
private fun StatCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(bottom = 10.dp).background(Panel, RoundedCornerShape(18.dp)).padding(15.dp)) {
        Text(title, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(7.dp))
        Text(value, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text(subtitle, color = Green, fontSize = 10.sp)
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun ModuleCard(title: String, description: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(
        Brush.horizontalGradient(listOf(Red, Color(0xFF9A0A19))), RoundedCornerShape(19.dp)
    ).padding(16.dp)) {
        Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(3.dp))
        Text(description, color = Color.White.copy(alpha = .9f), fontSize = 11.sp)
        Spacer(Modifier.height(11.dp))
        content()
    }
}

@Composable
private fun SliderLine(title: String, value: Float, min: Float = 0f, max: Float = 100f, onValue: (Float) -> Unit) {
    Text("$title  •  ${value.roundToInt()}", color = Color.White, fontSize = 12.sp)
    Slider(
        value = value.coerceIn(min, max), onValueChange = onValue, valueRange = min..max,
        colors = SliderDefaults.colors(
            thumbColor = Color.White, activeTrackColor = Color(0xFF151519),
            inactiveTrackColor = Color.White.copy(alpha = .35f)
        )
    )
}

@Composable
private fun MiniStatus(name: String, status: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Color(0xFF7F0B18), RoundedCornerShape(10.dp)).padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Circle, null, tint = Green, modifier = Modifier.size(7.dp))
        Spacer(Modifier.width(9.dp))
        Text(name, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), fontSize = 12.sp)
        Text(status, color = Color.White.copy(alpha = .8f), fontSize = 10.sp)
    }
}
