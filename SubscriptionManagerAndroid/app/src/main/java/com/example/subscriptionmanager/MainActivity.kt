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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.text.style.TextAlign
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

// --- تم و رنگ‌ها ---
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)
val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)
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
            LocalLayoutDirection.current = LayoutDirection.Rtl
            AppTheme { MainScreen(store, engineManager) }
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

// --- مدل داده ---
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

// --- صفحه اصلی ---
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

// --- صفحه خانه ---
@Composable
fun HomeScreen(onNavigate: (Screen) -> Unit) {
    Scaffold { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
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
                Triple("مدیریت اشتراک‌ها", Icons.Default.List, Screen.SUBSCRIPTIONS),
                Triple("استخراج کانفیگ", Icons.Default.Search, Screen.EXTRACT),
                Triple("ادغام کانفیگ‌ها", Icons.Default.MergeType, Screen.MERGE),
                Triple("تبدیل لینک", Icons.Default.SwapHoriz, Screen.CONVERT),
                Triple("تست سرعت و اتصال", Icons.Default.Speed, Screen.TEST),
                Triple("سرور محلی اشتراک", Icons.Default.Dns, Screen.SERVER),
                Triple("ارسال به v2rayNG", Icons.Default.Share, Screen.EXPORT),
                Triple("موتورهای Core", Icons.Default.Settings, Screen.ENGINES),
                Triple("تنظیمات", Icons.Default.Info, Screen.SETTINGS)
            )

            menuItems.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (title, icon, screen) ->
                        Card(
                            modifier = Modifier.weight(1f).clickable { onNavigate(screen) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = WhiteCard),
                            border = BorderStroke(1.dp, PurpleLight.copy(alpha = 0.3f))
                        ) {
                            Column(
                                Modifier.padding(16.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(icon, contentDescription = title, tint = PurplePrimary, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

// --- صفحه مدیریت اشتراک‌ها ---
@Composable
fun SubscriptionScreen(store: SubscriptionStore, onNavigate: (Screen) -> Unit) {
    var subs by remember { mutableStateOf(store.readSubscriptions()) }
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    ScreenScaffold("مدیریت اشتراک‌ها", onNavigate) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام اشتراک") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("لینک اشتراک (URL)") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            if (name.isNotBlank() && url.isNotBlank()) {
                isLoading = true
                CoroutineScope(Dispatchers.IO).launch {
                    val configs = SubscriptionManager.fetchSubscription(url)
                    withContext(Dispatchers.Main) {
                        store.addSubscription(Subscription(name = name, url = url, configCount = configs.size))
                        subs = store.readSubscriptions()
                        message = "اشتراک \"$name\" با ${configs.size} کانفیگ ذخیره شد"
                        name = ""
                        url = ""
                        isLoading = false
                    }
                }
            } else { message = "نام و لینک را وارد کنید" }
        }, modifier = Modifier.fillMaxWidth(), enabled = !isLoading) {
            Text(if (isLoading) "در حال دریافت..." else "افزودن اشتراک")
        }
        if (message.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = if (message.contains("ذخیره")) SuccessGreen else ErrorRed, fontSize = 13.sp)
        }
        Spacer(Modifier.height(16.dp))
        Divider()
        Spacer(Modifier.height(8.dp))
        Text("اشتراک‌های ذخیره‌شده: ${subs.size}", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        LazyColumn(Modifier.weight(1f)) {
            items(subs) { sub ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = WhiteCard)
                ) {
                    Row(Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(sub.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(sub.url.take(50) + if (sub.url.length > 50) "..." else "", fontSize = 11.sp, color = Color.Gray)
                            Text("${sub.configCount} کانفیگ", fontSize = 12.sp, color = PurplePrimary)
                        }
                        IconButton(onClick = { store.removeSubscription(sub.id); subs = store.readSubscriptions() }) {
                            Icon(Icons.Default.Delete, "حذف", tint = ErrorRed)
                        }
                    }
                }
            }
        }
    }
}

// --- صفحه استخراج ---
@Composable
fun ExtractScreen(store: SubscriptionStore, onNavigate: (Screen) -> Unit) {
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    ScreenScaffold("استخراج کانفیگ", onNavigate) {
        OutlinedTextField(
            value = input, onValueChange = { input = it },
            label = { Text("متن یا لینک Base64 را وارد کنید") },
            modifier = Modifier.fillMaxWidth().height(150.dp),
            minLines = 5
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val configs = SubscriptionManager.extractConfigs(input)
                result = configs.joinToString("\n")
                message = "${configs.size} کانفیگ استخراج شد"
                store.addConfigs(configs)
            }, modifier = Modifier.weight(1f)) { Text("استخراج") }
            OutlinedButton(onClick = { input = ""; result = ""; message = "" }, modifier = Modifier.weight(1f)) { Text("پاک کردن") }
        }
        if (message.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = SuccessGreen, fontWeight = FontWeight.Bold)
        }
        if (result.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Divider()
            Text("نتایج:", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(result, fontSize = 11.sp, modifier = Modifier.fillMaxWidth().background(WhiteCard).padding(8.dp))
        }
    }
}

// --- صفحه ادغام ---
@Composable
fun MergeScreen(store: SubscriptionStore, onNavigate: (Screen) -> Unit) {
    var message by remember { mutableStateOf("") }

    ScreenScaffold("ادغام کانفیگ‌ها", onNavigate) {
        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = WhiteCard), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("ادغام تمام اشتراک‌ها", fontWeight = FontWeight.Bold)
                Text("تمام کانفیگ‌های همه اشتراک‌ها ادغام شده و تکراری‌ها حذف می‌شوند", fontSize = 13.sp, color = Color.Gray)
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            val merged = SubscriptionManager.mergeAndDeduplicate(store.getAllConfigs())
            store.saveConfigs(merged)
            message = "${merged.size} کانفیگ یکتا پس از ادغام"
        }, modifier = Modifier.fillMaxWidth()) { Text("ادغام و حذف تکراری‌ها") }
        if (message.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = SuccessGreen, fontWeight = FontWeight.Bold)
        }
    }
}

// --- صفحه تبدیل ---
@Composable
fun ConvertScreen(store: SubscriptionStore, onNavigate: (Screen) -> Unit) {
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }

    ScreenScaffold("تبدیل لینک", onNavigate) {
        OutlinedTextField(
            value = input, onValueChange = { input = it },
            label = { Text("لینک یا متن کانفیگ") },
            modifier = Modifier.fillMaxWidth().height(120.dp), minLines = 4
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            val converted = SubscriptionManager.convertLinks(input)
            output = converted.joinToString("\n")
        }, modifier = Modifier.fillMaxWidth()) { Text("تبدیل") }
        if (output.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("خروجی تبدیل‌شده:", fontWeight = FontWeight.Bold)
            Text(output, fontSize = 11.sp, modifier = Modifier.fillMaxWidth().background(WhiteCard).padding(8.dp))
        }
    }
}

// --- صفحه تست ---
@Composable
fun TestScreen(store: SubscriptionStore, onNavigate: (Screen) -> Unit) {
    var configs by remember { mutableStateOf(store.getAllConfigs()) }
    var results by remember { mutableStateOf<List<TestResult>>(emptyList()) }
    var isTesting by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }

    ScreenScaffold("تست سرعت و اتصال", onNavigate) {
        Text("تعداد کانفیگ‌ها: ${configs.size}", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                isTesting = true
                results = emptyList()
                CoroutineScope(Dispatchers.IO).launch {
                    val testResults = mutableListOf<TestResult>()
                    configs.forEachIndexed { index, link ->
                        val result = ConfigTester.testConfig(link)
                        testResults.add(result)
                        withContext(Dispatchers.Main) {
                            results = testResults.toList()
                            progress = (index + 1f) / configs.size
                        }
                    }
                    withContext(Dispatchers.Main) { isTesting = false }
                }
            },
            modifier = Modifier.fillMaxWidth(), enabled = !isTesting && configs.isNotEmpty()
        ) { Text(if (isTesting) "در حال تست..." else "شروع تست همه کانفیگ‌ها") }
        if (isTesting) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(Modifier.weight(1f)) {
            itemsIndexed(results) { index, result ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = if (result.success) SuccessGreen.copy(alpha = 0.1f) else ErrorRed.copy(alpha = 0.1f))
                ) {
                    Row(Modifier.padding(10.dp).fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(configs.getOrElse(index) { "" }.take(50), fontSize = 11.sp)
                            Text(
                                if (result.success) "متصل | Ping: ${result.ping}ms" else "ناموفق: ${result.message}",
                                fontSize = 12.sp, color = if (result.success) SuccessGreen else ErrorRed
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- صفحه سرور محلی ---
@Composable
fun ServerScreen(store: SubscriptionStore, onNavigate: (Screen) -> Unit) {
    var serverOn by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("8766") }

    ScreenScaffold("سرور محلی اشتراک", onNavigate) {
        Text("سرور HTTP روی گوشی ایجاد می‌شود تا دستگاه‌های دیگر در شبکه بتوانند کانفیگ‌ها را دریافت کنند.", fontSize = 13.sp, color = Color.Gray)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value = port, onValueChange = { port = it }, label = { Text("پورت") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            if (!serverOn) {
                val p = port.toIntOrNull() ?: 8766
                LocalSubscriptionServer.start(store, p)
                serverOn = true
                address = localAddress()
            } else {
                LocalSubscriptionServer.stop()
                serverOn = false
                address = ""
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(if (serverOn) "توقف سرور" else "شروع سرور") }
        if (serverOn) {
            Spacer(Modifier.height(12.dp))
            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("سرور فعال است", color = SuccessGreen, fontWeight = FontWeight.Bold)
                    Text("آدرس: http://$address:$port/sub", fontSize = 14.sp)
                    Text("گوشی و دستگاه مقصد باید روی یک Wi-Fi باشند", fontSize = 12.sp, color = Color.Gray)
                }
            }
        }
    }
}

// --- صفحه خروجی ---
@Composable
fun ExportScreen(store: SubscriptionStore, onNavigate: (Screen) -> Unit) {
    var configs by remember { mutableStateOf(store.getAllConfigs()) }
    var message by remember { mutableStateOf("") }

    ScreenScaffold("ارسال به v2rayNG-Plus", onNavigate) {
        Text("تعداد کانفیگ‌ها: ${configs.size}", fontWeight = FontWeight.Bold)
        Text("خروجی را می‌توانید کپی کرده و در v2rayNG-Plus وارد کنید.", fontSize = 13.sp, color = Color.Gray)
        Spacer(Modifier.height(12.dp))
        val exportText = configs.joinToString("\n")
        Button(onClick = {
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND)
            intent.type = "text/plain"
            intent.putExtra(android.content.Intent.EXTRA_TEXT, exportText)
            onNavigate(Screen.HOME)
        }, modifier = Modifier.fillMaxWidth()) { Text("اشتراک‌گذاری متن") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            val file = java.io.File(store.context.filesDir, "configs_export.txt")
            file.writeText(exportText)
            val uri = androidx.core.content.FileProvider.getUriForFile(store.context, store.context.packageName + ".fileprovider", file)
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND)
            intent.type = "text/plain"
            intent.putExtra(android.content.Intent.EXTRA_STREAM, uri)
            intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            onNavigate(Screen.HOME)
        }, modifier = Modifier.fillMaxWidth()) { Text("اشتراک‌گذاری فایل") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            val file = java.io.File(store.context.filesDir, "configs_export.txt")
            file.writeText(exportText)
            message = "فایل ذخیره شد: ${file.absolutePath}"
        }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره فایل") }
        if (message.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = SuccessGreen, fontSize = 12.sp)
        }
    }
}

// --- صفحه موتورهای Core ---
@Composable
fun EngineScreen(engineManager: EngineManager, onNavigate: (Screen) -> Unit) {
    var engines by remember { mutableStateOf(engineManager.listEngines()) }
    var message by remember { mutableStateOf("") }

    ScreenScaffold("موتورهای Core", onNavigate) {
        Text("موتورهای اتصال واقعی برای تست کانفیگ. می‌توانید فایل‌های اجرایی را از GitHub Actions دانلود و به برنامه اضافه کنید.", fontSize = 13.sp, color = Color.Gray)
        Spacer(Modifier.height(16.dp))

        engines.forEach { engine ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = WhiteCard),
                border = BorderStroke(1.dp, if (engine.installed) SuccessGreen.copy(alpha = 0.5f) else Color.LightGray)
            ) {
                Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(engine.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            if (engine.installed) "نصب شده | نسخه: ${engine.version}" else "نصب نشده",
                            fontSize = 13.sp, color = if (engine.installed) SuccessGreen else Color.Gray
                        )
                        if (engine.path.isNotEmpty()) Text(engine.path, fontSize = 10.sp, color = Color.Gray)
                    }
                    Icon(
                        if (engine.installed) Icons.Default.CheckCircle else Icons.Default.Cancel,
                        null, tint = if (engine.installed) SuccessGreen else Color.Gray
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Divider()
        Spacer(Modifier.height(12.dp))

        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = PurplePrimary.copy(alpha = 0.05f)), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("راهنمای افزودن موتور", fontWeight = FontWeight.Bold, color = PurplePrimary)
                Spacer(Modifier.height(8.dp))
                Text("۱. به مخزن GitHub بروید", fontSize = 13.sp)
                Text("۲. فایل‌های باینری Xray و Sing-box را آپلود کنید", fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
                Text("   یا در Workflow فایل‌ها را دانلود کنید", fontSize = 12.sp, color = Color.Gray)
                Text("۳. در Actions، Artifacts را دانلود کنید", fontSize = 13.sp)
                Text("۴. فایل‌ها را به پوشه engines/ در حافظه گوشی کپی کنید", fontSize = 13.sp)
                Text("۵. بازگشت به این صفحه و بررسی وضعیت", fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Text("مسیر پوشه: Android/data/com.example.subscriptionmanager/files/engines/", fontSize = 11.sp, color = PurplePrimary)
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            engines = engineManager.listEngines()
            message = "وضعیت به‌روزرسانی شد"
        }, modifier = Modifier.fillMaxWidth()) { Text("بررسی مجدد") }
        if (message.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = SuccessGreen)
        }
    }
}

// --- صفحه تنظیمات ---
@Composable
fun SettingsScreen(store: SubscriptionStore, onNavigate: (Screen) -> Unit) {
    ScreenScaffold("تنظیمات", onNavigate) {
        Text("نسخه برنامه: 1.0.0", fontSize = 14.sp)
        Text("ساخته شده بر اساس پنل V2Ray ویندوزی", fontSize = 13.sp, color = Color.Gray)
        Spacer(Modifier.height(16.dp))
        Divider()
        Spacer(Modifier.height(12.dp))
        Text("درباره", fontWeight = FontWeight.Bold)
        Text("این برنامه منطق پنل PowerShell ویندوزی را به اندروید منتقل کرده است. موتورهای واقعی Xray و Sing-box از طریق بخش موتورهای Core قابل افزودن هستند.", fontSize = 13.sp, color = Color.Gray)
    }
}

// --- اسکلت صفحه ---
@Composable
fun ScreenScaffold(title: String, onNavigate: (Screen) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { onNavigate(Screen.HOME) }) {
                        Icon(Icons.Default.ArrowBack, "بازگشت")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PurplePrimary, titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).fillMaxSize().verticalScroll(rememberScrollState())) {
            content()
        }
    }
}

// --- مدیریت اشتراک ---
class SubscriptionStore(val context: Context) {
    private val prefs = context.getSharedPreferences("subscriptions", Context.MODE_PRIVATE)
    private val configsKey = "all_configs"
    private val subsKey = "subscriptions_list"

    fun readSubscriptions(): List<Subscription> {
        val json = prefs.getString(subsKey, "") ?: ""
        if (json.isBlank()) return emptyList()
        return try {
            json.split("|||").map { entry ->
                val parts = entry.split(":::")
                Subscription(id = parts[0], name = parts[1], url = parts[2], lastUpdated = parts[3].toLongOrNull() ?: 0, configCount = parts[4].toIntOrNull() ?: 0)
            }
        } catch (_: Exception) { emptyList() }
    }

    fun addSubscription(sub: Subscription) {
        val list = readSubscriptions().toMutableList()
        list.add(sub)
        prefs.edit().putString(subsKey, list.joinToString("|||") { "${it.id}:::${it.name}:::${it.url}:::${it.lastUpdated}:::${it.configCount}" }).apply()
        // Also fetch and store configs
        CoroutineScope(Dispatchers.IO).launch {
            val configs = SubscriptionManager.fetchSubscription(sub.url)
            val existing = getAllConfigs().toMutableList()
            existing.addAll(configs)
            saveConfigs(existing.distinct())
        }
    }

    fun removeSubscription(id: String) {
        val list = readSubscriptions().filter { it.id != id }
        prefs.edit().putString(subsKey, list.joinToString("|||") { "${it.id}:::${it.name}:::${it.url}:::${it.lastUpdated}:::${it.configCount}" }).apply()
    }

    fun getAllConfigs(): List<String> = (prefs.getString(configsKey, "") ?: "").lines().map { it.trim() }.filter { it.isNotBlank() }
    fun saveConfigs(configs: List<String>) { prefs.edit().putString(configsKey, configs.distinct().joinToString("\n")).apply() }
    fun addConfigs(configs: List<String>) { val existing = getAllConfigs().toMutableList(); existing.addAll(configs); saveConfigs(existing.distinct()) }
}

// --- مدیریت موتور ---
class EngineManager(val context: Context) {
    private val enginesDir = java.io.File(context.filesDir, "engines")

    init { if (!enginesDir.exists()) enginesDir.mkdirs() }

    fun listEngines(): List<EngineInfo> {
        val engines = mutableListOf<EngineInfo>()
        engines.add(checkEngine("Xray", "xray"))
        engines.add(checkEngine("Sing-box", "sing-box"))
        engines.add(checkEngine("Mihomo", "mihomo"))
        return engines
    }

    private fun checkEngine(name: String, binaryName: String): EngineInfo {
        val file = java.io.File(enginesDir, binaryName)
        if (file.exists() && file.canExecute()) {
            return EngineInfo(name = name, installed = true, version = "قرار داده شده", path = file.absolutePath)
        }
        return EngineInfo(name = name, installed = false, path = file.absolutePath)
    }

    fun getEnginePath(binaryName: String): String {
        val file = java.io.File(enginesDir, binaryName)
        return if (file.exists()) file.absolutePath else ""
    }
}

// --- دریافت اشتراک ---
object SubscriptionManager {
    private val client = OkHttpClient.Builder().connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS).readTimeout(30, java.util.concurrent.TimeUnit.SECONDS).build()

    fun fetchSubscription(url: String): List<String> {
        return try {
            val request = Request.Builder().url(url).header("User-Agent", "v2rayN/6.40").build()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return emptyList()
            extractConfigs(body)
        } catch (_: Exception) { emptyList() }
    }

    fun extractConfigs(raw: String): List<String> {
        val accepted = listOf("vless://", "vmess://", "trojan://", "ss://", "hysteria2://", "hy2://", "tuic://")
        val decoded = sequenceOf(raw, decodeBase64(raw)).filterNotNull().toList()
        return decoded.flatMap { body ->
            body.lineSequence().map { it.trim() }
                .filter { line -> accepted.any { line.startsWith(it, ignoreCase = true) } }
        }.distinct().toList()
    }

    fun mergeAndDeduplicate(configs: List<String>): List<String> = configs.distinct()

    fun convertLinks(input: String): List<String> {
        val configs = extractConfigs(input)
        return configs.map { link ->
            // Normalize - keep as-is for v2rayNG compatibility
            link.trim()
        }
    }

    private fun decodeBase64(value: String): String? = try {
        val clean = value.filterNot { it.isWhitespace() }
        val padded = clean + "=".repeat((4 - clean.length % 4) % 4)
        String(Base64.getDecoder().decode(padded), StandardCharsets.UTF_8)
    } catch (_: Exception) { null }
}

// --- تستر کانفیگ ---
object ConfigTester {
    fun testConfig(link: String): TestResult {
        return try {
            val startTime = System.currentTimeMillis()
            val protocol = detectProtocol(link)
            val host = extractHost(link)
            if (host.isBlank()) return TestResult(success = false, message = "آدرس سرور یافت نشد")
            // TCP connect test
            val socket = java.net.Socket()
            socket.connect(java.net.InetSocketAddress(host, 443), 5000)
            val ping = System.currentTimeMillis() - startTime
            socket.close()
            TestResult(success = true, ping = ping, message = "اتصال TCP برقرار شد")
        } catch (e: Exception) {
            TestResult(success = false, message = e.message ?: "خطا")
        }
    }

    private fun detectProtocol(link: String): String {
        val schemes = listOf("vless", "vmess", "trojan", "ss", "hysteria2", "tuic")
        return schemes.firstOrNull { link.startsWith("$it://", ignoreCase = true) } ?: "unknown"
    }

    private fun extractHost(link: String): String {
        return try {
            val withoutScheme = link.substringAfter("://")
            val afterAt = withoutScheme.substringAfter("@")
            val hostPart = afterAt.substringBefore("/").substringBefore(":").substringBefore("?")
            hostPart
        } catch (_: Exception) { "" }
    }
}

// --- سرور محلی ---
object LocalSubscriptionServer {
    @Volatile private var running = false
    @Volatile private var socket: ServerSocket? = null

    fun start(store: SubscriptionStore, port: Int = 8766) {
        if (running) return
        running = true
        thread(name = "subscription-http") {
            try {
                ServerSocket(port).use { server ->
                    socket = server
                    while (running) {
                        val client = server.accept()
                        thread { respond(client, store.getAllConfigs().joinToString("\n")) }
                    }
                }
            } catch (_: Exception) {
            } finally { running = false; socket = null }
        }
    }

    fun stop() { running = false; try { socket?.close() } catch (_: Exception) {} }

    private fun respond(client: Socket, body: String) {
        client.use { s ->
            try {
                val reader = s.getInputStream().bufferedReader()
                val request = reader.readLine() ?: ""
                while (reader.readLine()?.isNotEmpty() == true) { }
                val isSub = request.startsWith("GET /sub")
                val payload = if (isSub) body else "Not Found"
                val status = if (isSub) "200 OK" else "404 Not Found"
                val bytes = payload.toByteArray(Charsets.UTF_8)
                val out = s.getOutputStream()
                out.write(("HTTP/1.1 $status\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray())
                out.write(bytes)
                out.flush()
            } catch (_: Exception) {}
        }
    }
}

private fun localAddress(): String {
    return try {
        NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { !it.isLoopbackAddress && it.hostAddress?.contains(':') == false }
            ?.hostAddress ?: "127.0.0.1"
    } catch (_: Exception) { "127.0.0.1" }
}
