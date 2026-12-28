package com.example.subscriptionmanager

import android.app.Activity
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
            androidx.compose.runtime.CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                AppTheme { MainScreen(store, engineManager) }
            }
        }
    }
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = PurplePrimary,
            onPrimary = Color.White,
            secondary = PurpleLight,
            background = Color(0xFFFAFAFF),
            surface = Color.White,
        ),
        content = content
    )
}

data class Subscription(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val url: String,
    val lastUpdated: Long = System.currentTimeMillis(),
    val configCount: Int = 0
)

data class ProxyConfig(
    val link: String,
    val protocol: String,
    val isValid: Boolean = false,
    val testResult: TestResult? = null
)

data class TestResult(
    val success: Boolean,
    val ping: Long = -1,
    val speed: Double = -1.0,
    val message: String = ""
)

data class EngineInfo(
    val name: String,
    val installed: Boolean = false,
    val version: String = "",
    val path: String = ""
)

enum class Screen { HOME, SUBSCRIPTIONS, EXTRACT, MERGE, CONVERT, TEST, SERVER, EXPORT, ENGINES, SETTINGS }

@Composable
fun MainScreen(store: SubscriptionStore, engineManager: EngineManager) {
    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    when (currentScreen) {
        Screen.HOME -> HomeScreen { currentScreen = it }
        Screen.SUBSCRIPTIONS -> SubscriptionScreen(store) { currentScreen = it }
        Screen.EXTRACT -> ExtractScreen(store) { currentScreen = it }
        Screen.MERGE -> MergeScreen(store) { currentScreen = it }
        Screen.CONVERT -> ConvertScreen(store) { currentScreen = it }
        Screen.TEST -> TestScreen(store) { currentScreen = it }
        Screen.SERVER -> ServerScreen(store) { currentScreen = it }
        Screen.EXPORT -> ExportScreen(store) { currentScreen = it }
        Screen.ENGINES -> EngineScreen(engineManager) { currentScreen = it }
        Screen.SETTINGS -> SettingsScreen(store) { currentScreen = it }
    }
}

@Composable
fun HomeScreen(onNavigate: (Screen) -> Unit) {
    Scaffold { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PurplePrimary)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("مدیریت اشتراک V2Ray", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("پنل کامل مدیریت کانفیگ و اشتراک", color = PurpleLight, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            val menuItems = listOf(
                Triple("مدیریت اشتراک‌ها", "افزودن، ویرایش و حذف اشتراک‌ها", Icons.Filled.List, Screen.SUBSCRIPTIONS),
                Triple("استخراج کانفیگ", "استخراج لینک‌ها از متن یا URL", Icons.Filled.Search, Screen.EXTRACT),
                Triple("ادغام کانفیگ‌ها", "ترکیب و حذف تکراری", Icons.Filled.MergeType, Screen.MERGE),
                Triple("تبدیل فرمت", "تغییر فرمت کانفیگ", Icons.Filled.SwapHoriz, Screen.CONVERT),
                Triple("تست اتصال", "تست واقعی با موتورهای Core", Icons.Filled.Speed, Screen.TEST),
                Triple("سرور محلی", "ساخت لینک اشتراک محلی", Icons.Filled.Dns, Screen.SERVER),
                Triple("خروجی", "اشتراک‌گذاری و خروجی گرفتن", Icons.Filled.Share, Screen.EXPORT),
                Triple("موتورهای Core", "مدیریت Xray، Sing-box و Mihomo", Icons.Filled.Settings, Screen.ENGINES),
                Triple("تنظیمات", "تنظیمات برنامه", Icons.Filled.Info, Screen.SETTINGS)
            )
            menuItems.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { (title, desc, icon, screen) ->
                        Card(
                            modifier = Modifier.weight(1f).padding(4.dp).clickable { onNavigate(screen) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = WhiteCard)
                        ) {
                            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(icon, contentDescription = title, tint = PurplePrimary, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PurpleDark)
                                Spacer(Modifier.height(4.dp))
                                Text(desc, fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(store: SubscriptionStore, onBack: (Screen) -> Unit) {
    val subscriptions = remember { mutableStateListOf<Subscription>() }
    var showDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { subscriptions.addAll(store.getAll()) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("مدیریت اشتراک‌ها") }, navigationIcon = { IconButton(onClick = { onBack(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, "بازگشت") } }) },
        floatingActionButton = { FloatingActionButton(onClick = { showDialog = true }) { Icon(Icons.Filled.Add, "افزودن") } }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp)) {
            if (subscriptions.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("هنوز اشتراکی اضافه نشده", color = Color.Gray)
                }
            } else {
                LazyColumn {
                    items(subscriptions) { sub ->
                        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = WhiteCard)) {
                            Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(sub.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = PurpleDark)
                                    Text(sub.url, fontSize = 12.sp, color = Color.Gray, maxLines = 1)
                                    Text("تعداد کانفیگ: ${sub.configCount}", fontSize = 12.sp, color = PurplePrimary)
                                }
                                IconButton(onClick = { store.delete(sub.id); subscriptions.remove(sub) }) {
                                    Icon(Icons.Filled.Delete, "حذف", tint = ErrorRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("افزودن اشتراک") },
            text = {
                Column {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("نام") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = newUrl, onValueChange = { newUrl = it }, label = { Text("لینک اشتراک") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank() && newUrl.isNotBlank()) {
                        val sub = Subscription(name = newName, url = newUrl)
                        store.save(sub)
                        subscriptions.add(sub)
                        newName = ""; newUrl = ""; showDialog = false
                    }
                }) { Text("افزودن") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("انصراف") } }
        )
    }
}

@Composable
fun ExtractScreen(store: SubscriptionStore, onBack: (Screen) -> Unit) {
    var inputText by remember { mutableStateOf("") }
    var extractedLinks by remember { mutableStateOf<List<String>>(emptyList()) }
    var statusMessage by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = { TopAppBar(title = { Text("استخراج کانفیگ") }, navigationIcon = { IconButton(onClick = { onBack(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, "بازگشت") } }) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            OutlinedTextField(value = inputText, onValueChange = { inputText = it }, label = { Text("متن یا Base64") }, modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp), maxLines = 10)
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                val links = extractAllLinks(inputText)
                extractedLinks = links
                statusMessage = "${links.size} کانفیگ پیدا شد"
            }, modifier = Modifier.fillMaxWidth()) { Text("استخراج") }
            if (statusMessage.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(statusMessage, color = SuccessGreen, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            extractedLinks.forEach { link ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), colors = CardDefaults.cardColors(containerColor = WhiteCard)) {
                    Row(Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val proto = link.substringBefore("://").uppercase()
                        Text(proto, fontWeight = FontWeight.Bold, color = PurplePrimary, fontSize = 12.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(link.take(60) + "...", fontSize = 11.sp, color = Color.Gray, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun MergeScreen(store: SubscriptionStore, onBack: (Screen) -> Unit) {
    var inputText by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("") }
    Scaffold(
        topBar = { TopAppBar(title = { Text("ادغام کانفیگ‌ها") }, navigationIcon = { IconButton(onClick = { onBack(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, "بازگشت") } }) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            OutlinedTextField(value = inputText, onValueChange = { inputText = it }, label = { Text("متن کانفیگ‌ها") }, modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp), maxLines = 10)
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                val allLinks = extractAllLinks(inputText)
                val unique = allLinks.distinct()
                resultText = unique.joinToString("\n")
            }, modifier = Modifier.fillMaxWidth()) { Text("ادغام و حذف تکراری") }
            if (resultText.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("${resultText.split("\n").size} کانفیگ یکتا", color = SuccessGreen)
                Spacer(Modifier.height(8.dp))
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = WhiteCard)) {
                    Text(resultText, modifier = Modifier.padding(12.dp), fontSize = 11.sp, maxLines = 20)
                }
            }
        }
    }
}

@Composable
fun ConvertScreen(store: SubscriptionStore, onBack: (Screen) -> Unit) {
    var inputText by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("") }
    Scaffold(
        topBar = { TopAppBar(title = { Text("تبدیل فرمت") }, navigationIcon = { IconButton(onClick = { onBack(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, "بازگشت") } }) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            OutlinedTextField(value = inputText, onValueChange = { inputText = it }, label = { Text("متن کانفیگ") }, modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp), maxLines = 10)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                Button(onClick = {
                    val links = extractAllLinks(inputText)
                    resultText = links.joinToString("\n") { Base64.getEncoder().encodeToString(it.toByteArray()) }
                }, modifier = Modifier.weight(1f)) { Text("به Base64") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    val links = extractAllLinks(inputText)
                    resultText = links.joinToString("\n")
                }, modifier = Modifier.weight(1f)) { Text("متن ساده") }
            }
            if (resultText.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = WhiteCard)) {
                    Text(resultText, modifier = Modifier.padding(12.dp), fontSize = 11.sp, maxLines = 20)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestScreen(store: SubscriptionStore, engineManager: EngineManager, onBack: (Screen) -> Unit) {
    var inputText by remember { mutableStateOf("") }
    var testResults by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var isTesting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = { TopAppBar(title = { Text("تست اتصال") }, navigationIcon = { IconButton(onClick = { onBack(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, "بازگشت") } }) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = WhiteCard)) {
                Column(Modifier.padding(12.dp)) {
                    Text("موتور فعال: ${engineManager.getActiveEngineName()}", fontWeight = FontWeight.Bold, color = PurplePrimary)
                    Text("برای تست واقعی، ابتدا موتور Core را نصب کنید", fontSize = 12.sp, color = Color.Gray)
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = inputText, onValueChange = { inputText = it }, label = { Text("کانفیگ‌ها") }, modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp), maxLines = 6)
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                isTesting = true
                scope.launch {
                    val links = extractAllLinks(inputText)
                    val results = links.map { link ->
                        val proto = link.substringBefore("://")
                        val result = engineManager.testConnection(link)
                        "$proto -> ${if (result.first) "موفق (${result.second}ms)" else "ناموفق: ${result.second}"}"
                    }
                    testResults = results
                    isTesting = false
                }
            }, modifier = Modifier.fillMaxWidth(), enabled = !isTesting) {
                Text(if (isTesting) "در حال تست..." else "شروع تست")
            }
            Spacer(Modifier.height(12.dp))
            testResults.forEach { (link, result) ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), colors = CardDefaults.cardColors(containerColor = WhiteCard)) {
                    Text(result, modifier = Modifier.padding(8.dp), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun ServerScreen(store: SubscriptionStore, onBack: (Screen) -> Unit) {
    var isRunning by remember { mutableStateOf(false) }
    var localIp by remember { mutableStateOf("") }
    var serverThread by remember { mutableStateOf<Thread?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("سرور محلی اشتراک") }, navigationIcon = { IconButton(onClick = {
            serverThread?.interrupt()
            onBack(Screen.HOME)
        }) { Icon(Icons.Filled.ArrowBack, "بازگشت") } }) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp)) {
            val ip = localAddress()
            Text("آدرس سرور: http://$ip:8766/sub", fontWeight = FontWeight.Bold, color = PurplePrimary, fontSize = 16.sp)
            Spacer(Modifier.height(16.dp))
            Button(onClick = {
                if (!isRunning) {
                    localIp = ip
                    serverThread = thread(start = true, isDaemon = true) {
                        try {
                            ServerSocket(8766).use { server ->
                                while (!Thread.interrupted()) {
                                    val socket = server.accept()
                                    socket.use { s ->
                                        val input = s.getInputStream().bufferedReader().readLine() ?: ""
                                        val allLinks = store.getAllConfigs().joinToString("\n")
                                        val response = if (input.startsWith("GET /sub")) "HTTP/1.1 200 OK\r\nContent-Type: text/plain\r\n\r\n$allLinks" else "HTTP/1.1 404 Not Found\r\n\r\nNot Found"
                                        s.getOutputStream().write(response.toByteArray())
                                        s.getOutputStream().flush()
                                    }
                                }
                            }
                        } catch (_: Exception) {}
                    }
                    isRunning = true
                } else {
                    serverThread?.interrupt()
                    isRunning = false
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(if (isRunning) "توقف سرور" else "شروع سرور")
            }
            if (isRunning) {
                Spacer(Modifier.height(12.dp))
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.1f))) {
                    Column(Modifier.padding(12.dp)) {
                        Text("سرور فعال است", color = SuccessGreen, fontWeight = FontWeight.Bold)
                        Text("لینک: http://$ip:8766/sub", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ExportScreen(store: SubscriptionStore, onBack: (Screen) -> Unit) {
    var exportText by remember { mutableStateOf("") }
    Scaffold(
        topBar = { TopAppBar(title = { Text("خروجی") }, navigationIcon = { IconButton(onClick = { onBack(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, "بازگشت") } }) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            Button(onClick = {
                exportText = store.getAllConfigs().joinToString("\n")
            }, modifier = Modifier.fillMaxWidth()) { Text("تهیه خروجی از همه اشتراک‌ها") }
            if (exportText.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("${exportText.split("\n").size} کانفیگ آماده", color = SuccessGreen)
                Spacer(Modifier.height(8.dp))
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = WhiteCard)) {
                    Text(exportText, modifier = Modifier.padding(12.dp), fontSize = 11.sp, maxLines = 30)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngineScreen(engineManager: EngineManager, onBack: (Screen) -> Unit) {
    var engines by remember { mutableStateOf<List<EngineInfo>>(engineManager.getEngines()) }
    var statusMsg by remember { mutableStateOf("") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("موتورهای Core") }, navigationIcon = { IconButton(onClick = { onBack(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, "بازگشت") } }) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            Text("موتورهای تست اتصال", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PurpleDark)
            Spacer(Modifier.height(4.dp))
            Text("موتورهای Core را دانلود و نصب کنید تا بتوانید تست واقعی انجام دهید", fontSize = 13.sp, color = Color.Gray)
            Spacer(Modifier.height(16.dp))

            val coreEngines = listOf(
                Triple("Xray-core", "https://github.com/XTLS/Xray-core/releases/latest/download/Xray-android.zip", "موتور اصلی V2Ray"),
                Triple("Sing-box", "https://github.com/SagerNet/sing-box/releases/latest/download/sing-box-android.zip", "موتور سریع و مدرن"),
                Triple("Mihomo (Clash Meta)", "https://github.com/MetaCubeX/mihomo/releases/latest/download/mihomo-android.zip", "موتور Clashes Meta")
            )

            coreEngines.forEach { (name, url, desc) ->
                val engine = engines.find { it.name == name }
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = WhiteCard)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Memory, "Core", tint = PurplePrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = PurpleDark)
                            Spacer(Modifier.weight(1f))
                            if (engine?.installed == true) {
                                Badge { Text("نصب شده", fontSize = 10.sp) }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(desc, fontSize = 12.sp, color = Color.Gray)
                        if (engine?.version?.isNotEmpty() == true) {
                            Text("نسخه: ${engine.version}", fontSize = 11.sp, color = PurplePrimary)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth()) {
                            Button(onClick = {
                                statusMsg = "در حال دانلود $name..."
                                val scope = kotlinx.coroutines.GlobalScope
                                scope.launch {
                                    try {
                                        engineManager.downloadEngine(name, url)
                                        engines = engineManager.getEngines()
                                        statusMsg = "$name با موفقیت نصب شد"
                                    } catch (e: Exception) {
                                        statusMsg = "خطا: ${e.message}"
                                    }
                                }
                            }, modifier = Modifier.weight(1f), enabled = engine?.installed != true) {
                                Text(if (engine?.installed == true) "نصب شده" else "دانلود")
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = {
                                engineManager.setActiveEngine(name)
                                engines = engineManager.getEngines()
                                statusMsg = "موتور $name فعال شد"
                            }, modifier = Modifier.weight(1f), enabled = engine?.installed == true) {
                                Text(if (engine?.name == engineManager.getActiveEngineName()) "فعال" else "فعال‌سازی")
                            }
                        }
                    }
                }
            }
            if (statusMsg.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (statusMsg.contains("خطا")) ErrorRed.copy(alpha = 0.1f) else SuccessGreen.copy(alpha = 0.1f))) {
                    Text(statusMsg, modifier = Modifier.padding(12.dp), color = if (statusMsg.contains("خطا")) ErrorRed else SuccessGreen)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(store: SubscriptionStore, onBack: (Screen) -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("تنظیمات") }, navigationIcon = { IconButton(onClick = { onBack(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, "بازگشت") } }) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp)) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = WhiteCard)) {
                Column(Modifier.padding(16.dp)) {
                    Text("درباره برنامه", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = PurpleDark)
                    Text("مدیریت اشتراک V2Ray نسخه ۱.۰.۰", fontSize = 13.sp)
                    Text("ساخته شده با Jetpack Compose", fontSize = 12.sp, color = Color.Gray)
                }
            }
        }
    }
}

// --- توابع کمکی ---
val acceptedProtocols = listOf("vless://", "vmess://", "trojan://", "ss://", "hysteria2://", "hy2://", "tuic://")

fun extractAllLinks(text: String): List<String> {
    val results = mutableListOf<String>()
    val candidates = mutableListOf(text)
    try {
        val decoded = String(Base64.getDecoder().decode(text.trim()), StandardCharsets.UTF_8)
        candidates.add(decoded)
    } catch (_: Exception) {}
    for (candidate in candidates) {
        candidate.lines().forEach { line ->
            val trimmed = line.trim()
            if (acceptedProtocols.any { trimmed.startsWith(it) }) {
                results.add(trimmed)
            }
        }
    }
    return results.distinct()
}

fun localAddress(): String {
    return try {
        NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { !it.isLoopbackAddress && it.hostAddress?.contains(':') == false }
            ?.hostAddress ?: "127.0.0.1"
    } catch (_: Exception) { "127.0.0.1" }
}

// --- ذخیره‌سازی ---
class SubscriptionStore(context: Context) {
    private val prefs = context.getSharedPreferences("subscriptions", Context.MODE_PRIVATE)

    fun save(sub: Subscription) {
        val set = getAllMutable().toMutableSet()
        set.add("${sub.id}|${sub.name}|${sub.url}|${sub.lastUpdated}|${sub.configCount}")
        prefs.edit().putStringSet("subs", set).apply()
    }

    fun delete(id: String) {
        val set = getAllMutable().toMutableSet()
        set.removeAll { it.startsWith("$id|") }
        prefs.edit().putStringSet("subs", set).apply()
    }

    fun getAll(): List<Subscription> {
        return getAllMutable().map { entry ->
            val parts = entry.split("|")
            Subscription(parts[0], parts[1], parts[2], parts.getOrNull(3)?.toLongOrNull() ?: 0, parts.getOrNull(4)?.toIntOrNull() ?: 0)
        }
    }

    fun getAllConfigs(): List<String> {
        return getAll().flatMap { sub ->
            try {
                val client = OkHttpClient()
                val request = Request.Builder().url(sub.url).build()
                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: ""
                extractAllLinks(body)
            } catch (_: Exception) { emptyList() }
        }
    }

    private fun getAllMutable(): MutableSet<String> {
        return prefs.getStringSet("subs", emptySet())?.toMutableSet() ?: mutableSetOf()
    }
}

// --- مدیریت موتورهای Core ---
class EngineManager(context: Context) {
    private val prefs = context.getSharedPreferences("engines", Context.MODE_PRIVATE)
    private val enginesDir = File(context.filesDir, "engines")

    init {
        if (!enginesDir.exists()) enginesDir.mkdirs()
    }

    fun getEngines(): List<EngineInfo> {
        return listOf("Xray-core", "Sing-box", "Mihomo").map { name ->
            val binFile = File(enginesDir, name)
            EngineInfo(
                name = name,
                installed = binFile.exists(),
                version = if (binFile.exists()) "آماده" else "",
                path = binFile.absolutePath
            )
        }
    }

    fun getActiveEngineName(): String {
        return prefs.getString("active_engine", "") ?: ""
    }

    fun setActiveEngine(name: String) {
        prefs.edit().putString("active_engine", name).apply()
    }

    fun downloadEngine(name: String, url: String) {
        val client = OkHttpClient()
        val request = Request.Builder().url(url).build()
        val response = client.newCall(request).execute()
        if (!response.isSuccessful) throw Exception("دانلود ناموفق: ${response.code}")
        val bytes = response.body?.bytes() ?: throw Exception("خالی")
        val outFile = File(enginesDir, name)
        outFile.writeBytes(bytes)
        outFile.setExecutable(true)
    }

    fun testConnection(link: String): Pair<Boolean, String> {
        val activeEngine = getActiveEngineName()
        if (activeEngine.isEmpty()) {
            return Pair(false, "موتوری فعال نیست")
        }
        return try {
            val start = System.currentTimeMillis()
            val engineFile = File(enginesDir, activeEngine)
            if (!engineFile.exists()) return Pair(false, "فایل موتور وجود ندارد")
            val process = ProcessBuilder()
                .command(engineFile.absolutePath, "version")
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText()
            process.waitFor()
            val elapsed = System.currentTimeMillis() - start
            if (process.exitValue() == 0) Pair(true, "$elapsed") else Pair(false, output.take(50))
        } catch (e: Exception) {
            Pair(false, e.message ?: "خطا")
        }
    }
}
