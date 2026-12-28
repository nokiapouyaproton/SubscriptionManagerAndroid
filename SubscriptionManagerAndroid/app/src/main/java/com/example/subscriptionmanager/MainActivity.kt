package com.example.subscriptionmanager

import android.app.Activity
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.Base64
import kotlin.concurrent.thread

val PurplePrimary = Color(0xFF7C4DFF)
val PurpleLight = Color(0xFFB388FF)
val PurpleDark = Color(0xFF4A148C)
val WhiteCard = Color(0xFFF5F5FF)
val SuccessGreen = Color(0xFF4CAF50)
val ErrorRed = Color(0xFFF44336)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = SubscriptionStore(this)
        val engineManager = EngineManager(this)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AppTheme { MainScreen(store, engineManager) }
            }
        }
    }
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = PurplePrimary, onPrimary = Color.White,
            secondary = PurpleLight, background = Color(0xFFFAFAFF), surface = Color.White
        ), content = content
    )
}

data class MenuItem(val title: String, val desc: String, val icon: ImageVector, val screen: Screen)
data class Subscription(val id: String = java.util.UUID.randomUUID().toString(), val name: String, val url: String, val lastUpdated: Long = System.currentTimeMillis(), val configCount: Int = 0)
data class ProxyConfig(val link: String, val protocol: String, val isValid: Boolean = false)
data class TestResult(val success: Boolean, val ping: Long = -1L, val speed: Double = -1.0, val message: String = "")
data class EngineInfo(val name: String, var installed: Boolean = false, var version: String = "", var path: String = "")

enum class Screen { HOME, SUBSCRIPTIONS, EXTRACT, MERGE, CONVERT, TEST, SERVER, EXPORT, ENGINES, SETTINGS }

class EngineManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("engines", Context.MODE_PRIVATE)
    private val enginesDir = File(context.filesDir, "engines").apply { mkdirs() }
    fun getEngines(): List<EngineInfo> {
        return listOf("Xray", "Sing-box", "Mihomo").map { name ->
            val f = File(enginesDir, name.lowercase())
            EngineInfo(name, f.exists(), if (f.exists()) "installed" else "", f.absolutePath)
        }
    }
    fun installEngine(name: String, bytes: ByteArray): Boolean {
        return try {
            val file = File(enginesDir, name.lowercase())
            file.parentFile?.mkdirs(); file.writeBytes(bytes); file.setExecutable(true); true
        } catch (e: Exception) { false }
    }
    fun deleteEngine(name: String): Boolean {
        val f = File(enginesDir, name.lowercase()); return if (f.exists()) f.delete() else false
    }
    fun getEnginePath(name: String): String? {
        val f = File(enginesDir, name.lowercase()); return if (f.exists()) f.absolutePath else null
    }
}

class SubscriptionStore(activity: Activity) {
    private val prefs = activity.getSharedPreferences("subscriptions", Activity.MODE_PRIVATE)
    fun read(): List<String> = prefs.getString("items", "")!!.lines().map { it.trim() }.filter { it.isNotBlank() }.distinct()
    fun save(items: List<String>) { prefs.edit().putString("items", items.distinct().joinToString("\n")).apply() }
    fun getAll(): List<Subscription> {
        val names = prefs.getString("sub_names", "") ?: ""
        val urls = prefs.getString("sub_urls", "") ?: ""
        val nList = names.split("\n").filter { it.isNotBlank() }
        val uList = urls.split("\n").filter { it.isNotBlank() }
        return nList.zip(uList).map { (n, u) -> Subscription(name = n, url = u) }
    }
    fun addSubscription(name: String, url: String) {
        val existing = getAll().toMutableList(); existing.add(Subscription(name = name, url = url))
        prefs.edit().putString("sub_names", existing.joinToString("\n") { it.name }).apply()
        prefs.edit().putString("sub_urls", existing.joinToString("\n") { it.url }).apply()
    }
    fun removeSubscription(index: Int) {
        val list = getAll().toMutableList(); if (index < list.size) { list.removeAt(index) }
        prefs.edit().putString("sub_names", list.joinToString("\n") { it.name }).apply()
        prefs.edit().putString("sub_urls", list.joinToString("\n") { it.url }).apply()
    }
    fun addFromText(text: String): Int {
        val found = extract(text); save(read() + found); return found.size
    }
    fun remove(index: Int) { save(read().filterIndexed { i, _ -> i != index }) }
    fun exportText(): String = read().joinToString("\n")
    private fun extract(raw: String): List<String> {
        val decoded = sequenceOf(raw, decodeBase64(raw)).filterNotNull().toList()
        val accepted = listOf("vless://", "vmess://", "trojan://", "ss://", "hysteria2://", "hy2://", "tuic://")
        return decoded.flatMap { body -> body.lineSequence().map { it.trim() }.filter { line -> accepted.any { line.startsWith(it, ignoreCase = true) } }.toList() }.distinct()
    }
    private fun decodeBase64(value: String): String? = try {
        String(Base64.getDecoder().decode(value.filterNot { it.isWhitespace() }), StandardCharsets.UTF_8)
    } catch (_: Exception) { null }
}

@Composable
fun MainScreen(store: SubscriptionStore, engineManager: EngineManager) {
    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    when (currentScreen) {
        Screen.HOME -> HomeScreen { currentScreen = it }
        Screen.SUBSCRIPTIONS -> PlaceholderScreen("مدیریت اشتراک‌ها", store, onBack = { currentScreen = it })
        Screen.EXTRACT -> PlaceholderScreen("استخراج کانفیگ", store, onBack = { currentScreen = it })
        Screen.MERGE -> PlaceholderScreen("ادغام کانفیگ‌ها", store, onBack = { currentScreen = it })
        Screen.CONVERT -> PlaceholderScreen("تبدیل فرمت", store, onBack = { currentScreen = it })
        Screen.TEST -> PlaceholderScreen("تست اتصال", store, onBack = { currentScreen = it })
        Screen.SERVER -> ServerScreen(store) { currentScreen = it }
        Screen.EXPORT -> PlaceholderScreen("خروجی و اشتراک‌گذاری", store, onBack = { currentScreen = it })
        Screen.ENGINES -> EngineScreen(engineManager) { currentScreen = it }
        Screen.SETTINGS -> PlaceholderScreen("تنظیمات", store, onBack = { currentScreen = it })
    }
}

@Composable
fun HomeScreen(onNavigate: (Screen) -> Unit) {
    Scaffold { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PurplePrimary)) {
                Column(Modifier.padding(20.dp)) {
                    Text("مدیریت اشتراک V2Ray", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp)); Text("پنل کامل مدیریت کانفیگ و اشتراک", color = PurpleLight, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            val menuItems = listOf(
                MenuItem("مدیریت اشتراک‌ها", "افزودن، ویرایش و حذف", Icons.Filled.List, Screen.SUBSCRIPTIONS),
                MenuItem("استخراج کانفیگ", "از متن یا URL", Icons.Filled.Search, Screen.EXTRACT),
                MenuItem("ادغام کانفیگ‌ها", "ترکیب و حذف تکراری", Icons.Filled.MergeType, Screen.MERGE),
                MenuItem("تبدیل فرمت", "تغییر فرمت کانفیگ", Icons.Filled.SwapHoriz, Screen.CONVERT),
                MenuItem("تست اتصال", "تست واقعی با Core", Icons.Filled.Speed, Screen.TEST),
                MenuItem("سرور محلی", "ساخت لینک اشتراک", Icons.Filled.Dns, Screen.SERVER),
                MenuItem("خروجی", "اشتراک‌گذاری خروجی", Icons.Filled.Share, Screen.EXPORT),
                MenuItem("موتورهای Core", "Xray و Sing-box", Icons.Filled.Settings, Screen.ENGINES),
                MenuItem("تنظیمات", "تنظیمات برنامه", Icons.Filled.Info, Screen.SETTINGS)
            )
            menuItems.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { item ->
                        Card(modifier = Modifier.weight(1f).padding(4.dp).clickable { onNavigate(item.screen) }, shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = WhiteCard)) {
                            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(item.icon, contentDescription = item.title, tint = PurplePrimary, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(8.dp)); Text(item.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PurpleDark)
                                Spacer(Modifier.height(4.dp)); Text(item.desc, fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    if (row.size == 1) { Spacer(Modifier.weight(1f).padding(4.dp)) }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceholderScreen(title: String, store: SubscriptionStore, onBack: (Screen) -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(title) }, navigationIcon = { IconButton(onClick = { onBack(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, "بازگشت") } }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PurpleDark)
            Spacer(Modifier.height(8.dp)); Text("این بخش در مرحله بعد تکمیل می‌شود", color = Color.Gray)
            Spacer(Modifier.height(16.dp)); Button(onClick = { onBack(Screen.HOME) }) { Text("بازگشت به منوی اصلی") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngineScreen(engineManager: EngineManager, onBack: (Screen) -> Unit) {
    var engines by remember { mutableStateOf(engineManager.getEngines()) }
    var statusMsg by remember { mutableStateOf("") }
    Scaffold(topBar = { TopAppBar(title = { Text("موتورهای Core") }, navigationIcon = { IconButton(onClick = { onBack(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, "بازگشت") } }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            Text("در این بخش می‌توانید موتورهای Xray، Sing-box و Mihomo را نصب یا حذف کنید.", fontSize = 14.sp, color = Color.Gray)
            Spacer(Modifier.height(16.dp))
            engines.forEach { engine ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = WhiteCard)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(engine.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = PurpleDark)
                                Text(if (engine.installed) "نصب شده" else "نصب نشده", fontSize = 12.sp, color = if (engine.installed) SuccessGreen else Color.Gray)
                            }
                            Row {
                                if (engine.installed) {
                                    OutlinedButton(onClick = { engineManager.deleteEngine(engine.name); engines = engineManager.getEngines(); statusMsg = "${engine.name} حذف شد" }) { Text("حذف") }
                                } else {
                                    Button(onClick = { statusMsg = "برای ${engine.name} فایل باینری را از منابع رسمی دانلود و اینجا بارگذاری کنید" }) { Text("نصب") }
                                }
                            }
                        }
                    }
                }
            }
            if (statusMsg.isNotEmpty()) { Spacer(Modifier.height(12.dp)); Text(statusMsg, color = PurplePrimary, fontSize = 13.sp) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerScreen(store: SubscriptionStore, onBack: (Screen) -> Unit) {
    var serverOn by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    Scaffold(topBar = { TopAppBar(title = { Text("سرور محلی اشتراک") }, navigationIcon = { IconButton(onClick = { onBack(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, "بازگشت") } }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp)) {
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = WhiteCard), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("سرور HTTP روی پورت 8766", fontWeight = FontWeight.Bold, color = PurpleDark)
                    Spacer(Modifier.height(8.dp)); Text("با شروع سرور، یک لینک اشتراک محلی ساخته می‌شود که دستگاه‌های هم شبکه می‌توانند از آن کانفیگ‌ها را دریافت کنند.", fontSize = 13.sp, color = Color.Gray)
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = {
                if (!serverOn) { LocalSubscriptionServer.start(store); serverOn = true; address = localAddress(); message = "سرور شروع شد" }
                else { LocalSubscriptionServer.stop(); serverOn = false; address = ""; message = "سرور متوقف شد" }
            }, modifier = Modifier.fillMaxWidth()) { Text(if (serverOn) "توقف سرور" else "شروع سرور") }
            if (serverOn) {
                Spacer(Modifier.height(12.dp))
                Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("آدرس اشتراک:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("http://$address:8766/sub", color = PurplePrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (message.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Text(message, color = PurplePrimary) }
        }
    }
}

private fun localAddress(): String {
    return try {
        NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
            .firstOrNull { !it.isLoopbackAddress && it.hostAddress?.contains(':') == false }?.hostAddress ?: "127.0.0.1"
    } catch (_: Exception) { "127.0.0.1" }
}

object LocalSubscriptionServer {
    @Volatile private var running = false
    @Volatile private var socket: ServerSocket? = null
    fun start(store: SubscriptionStore) {
        if (running) return; running = true
        thread(name = "subscription-http") {
            try { ServerSocket(8766).use { server -> socket = server; while (running) { val client = server.accept(); thread { respond(client, store.exportText()) } } } } catch (_: Exception) {} finally { running = false; socket = null }
        }
    }
    fun stop() { running = false; try { socket?.close() } catch (_: Exception) {} }
    private fun respond(client: Socket, body: String) {
        client.use { s ->
            try {
                val reader = s.getInputStream().bufferedReader(); val request = reader.readLine() ?: ""
                while (reader.readLine()?.isNotEmpty() == true) { }
                val isSub = request.startsWith("GET /sub"); val payload = if (isSub) body else "Not Found"; val status = if (isSub) "200 OK" else "404 Not Found"
                val bytes = payload.toByteArray(Charsets.UTF_8); val out = s.getOutputStream()
                out.write(("HTTP/1.1 $status\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray())
                out.write(bytes); out.flush()
            } catch (_: Exception) {}
        }
    }
}
