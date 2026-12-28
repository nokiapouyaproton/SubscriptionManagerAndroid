package com.example.subscriptionmanager

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.Base64
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = SubscriptionStore(this)
        setContent { ManagerScreen(store) }
    }
}

class SubscriptionStore(activity: Activity) {
    private val prefs = activity.getSharedPreferences("subscriptions", Activity.MODE_PRIVATE)
    fun read(): List<String> = prefs.getString("items", "")!!.lines()
        .map { it.trim() }.filter { it.isNotBlank() }.distinct()
    fun save(items: List<String>) { prefs.edit().putString("items", items.distinct().joinToString("\n")).apply() }
    fun addFromText(text: String): Int {
        val found = extract(text)
        save(read() + found)
        return found.size
    }
    fun remove(index: Int) { save(read().filterIndexed { i, _ -> i != index }) }
    fun exportText(): String = read().joinToString("\n")
    private fun extract(raw: String): List<String> {
        val decoded = sequenceOf(raw, decodeBase64(raw)).filterNotNull().toList()
        val accepted = listOf("vless://", "vmess://", "trojan://", "ss://", "hysteria2://", "hy2://", "tuic://")
        return decoded.flatMap { body ->
            body.lineSequence().map { it.trim() }
                .filter { line -> accepted.any { line.startsWith(it, ignoreCase = true) } }
                .toList()
        }.distinct()
    }
    private fun decodeBase64(value: String): String? = try {
        val clean = value.filterNot { it.isWhitespace() }
        String(Base64.getDecoder().decode(clean), StandardCharsets.UTF_8)
    } catch (_: Exception) { null }
}

@Composable
fun ManagerScreen(store: SubscriptionStore) {
    var entries by remember { mutableStateOf(store.read()) }
    var input by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("آماده") }
    var serverOn by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }

    MaterialTheme {
        Scaffold { pad ->
            Column(Modifier.padding(pad).padding(16.dp).fillMaxSize()) {
                Text("مدیریت اشتراک", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text("نسخه اولیه اندروید — مدیریت، استخراج و ادغام لینک‌ها")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = input, onValueChange = { input = it },
                    label = { Text("لینک اشتراک یا کانفیگ‌ها را وارد کنید") },
                    modifier = Modifier.fillMaxWidth(), minLines = 3
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val count = store.addFromText(input)
                        entries = store.read()
                        message = "$count لینک شناسایی شد"
                        input = ""
                    }) { Text("استخراج و افزودن") }
                    OutlinedButton(onClick = {
                        entries = store.read().distinct()
                        store.save(entries)
                        message = "ادغام و حذف تکراری‌ها انجام شد"
                    }) { Text("ادغام") }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        input = store.exportText()
                        message = "خروجی در کادر قرار گرفت"
                    }) { Text("خروجی گرفتن") }
                    Button(onClick = {
                        if (!serverOn) {
                            LocalSubscriptionServer.start(store)
                            serverOn = true
                            address = localAddress()
                            message = "سرور در حال اجراست"
                        } else {
                            LocalSubscriptionServer.stop()
                            serverOn = false
                            address = ""
                            message = "سرور متوقف شد"
                        }
                    }) { Text(if (serverOn) "توقف سرور" else "شروع سرور") }
                }
                if (serverOn) {
                    Spacer(Modifier.height(6.dp))
                    Text("آدرس اشتراک: http://$address:8766/sub")
                    Text("گوشی و دستگاه مقصد باید روی یک شبکه Wi‑Fi باشند.")
                }
                Spacer(Modifier.height(8.dp))
                Text("وضعیت: $message")
                Divider(Modifier.padding(vertical = 8.dp))
                Text("کانفیگ‌ها: ${entries.size}")
                LazyColumn(Modifier.weight(1f)) {
                    itemsIndexed(entries) { index, item ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.take(72), modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                store.remove(index)
                                entries = store.read()
                            }) { Text("حذف") }
                        }
                        Divider()
                    }
                }
                Divider()
                Spacer(Modifier.height(8.dp))
                Text("تست واقعی Xray / sing-box: هنوز متصل نشده است؛ این مرحله به باینری/کتابخانه اندرویدی معتبر و لایه VPN نیاز دارد.")
                Text("این نسخه فعلاً تست سرعت واقعی یا تونل VPN اجرا نمی‌کند.", style = MaterialTheme.typography.bodySmall)
            }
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

object LocalSubscriptionServer {
    @Volatile private var running = false
    @Volatile private var socket: ServerSocket? = null

    fun start(store: SubscriptionStore) {
        if (running) return
        running = true
        thread(name = "subscription-http") {
            try {
                ServerSocket(8766).use { server ->
                    socket = server
                    while (running) {
                        val client = server.accept()
                        thread { respond(client, store.exportText()) }
                    }
                }
            } catch (_: Exception) {
            } finally { running = false; socket = null }
        }
    }

    fun stop() {
        running = false
        try { socket?.close() } catch (_: Exception) {}
    }

    private fun respond(client: Socket, body: String) {
        client.use { s ->
            try {
                val reader = s.getInputStream().bufferedReader()
                val request = reader.readLine() ?: ""
                while (reader.readLine()?.isNotEmpty() == true) { }
                val payload = if (request.startsWith("GET /sub")) body else "Not Found"
                val status = if (request.startsWith("GET /sub")) "200 OK" else "404 Not Found"
                val bytes = payload.toByteArray(Charsets.UTF_8)
                val out = s.getOutputStream()
                out.write(("HTTP/1.1 $status\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray())
                out.write(bytes)
                out.flush()
            } catch (_: Exception) {}
        }
    }
}
