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
                        Text(proto, fontWeight = FontWeight.Bold, color = PurplePrimary, fontSize =
