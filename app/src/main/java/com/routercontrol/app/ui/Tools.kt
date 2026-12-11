package com.routercontrol.app.ui

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.os.Process
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.random.Random

// v1.12.0 phone-side tools (stage 1 of the "راوتري" capabilities): speed
// test, ping, DNS test, Wi-Fi signal, phone data usage. None of these talk
// to the router admin API — they measure from the phone itself, so they
// cannot break the parental-control core.

enum class ToolRoute { Grid, Speed, Ping, Dns, WifiSignal, DataUsage, Schedule, Diagnostics }

private fun fmtBytes(bytes: Long): String {
    val gb = bytes / 1_000_000_000.0
    val mb = bytes / 1_000_000.0
    return when {
        gb >= 1.0 -> "%.2f GB".format(gb)
        mb >= 1.0 -> "%.1f MB".format(mb)
        else -> "%.0f KB".format(bytes / 1000.0)
    }
}

object ToolsScreens {

    @Composable
    fun Grid(onOpen: (ToolRoute) -> Unit) {
        val pal = LocalPalette.current
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PageHeader(title = "الأدوات", subtitle = "افحص شبكتك وسرعتك")
            // Wide speed-test card, like the reference.
            AppCard(onClick = { onOpen(ToolRoute.Speed) }) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconTile(Icons.Rounded.Speed, pal.green, size = 58)
                    Column(Modifier.weight(1f)) {
                        Text("اختبار السرعة", color = pal.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("قياس سرعة الإنترنت", color = pal.muted, fontSize = 13.sp)
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(14.dp)).background(pal.primary)
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text("ابدأ", color = pal.onPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ToolTile(Modifier.weight(1f), Icons.Rounded.NetworkPing, pal.blue, "اختبار Ping", "اختبار وقت الاستجابة") { onOpen(ToolRoute.Ping) }
                ToolTile(Modifier.weight(1f), Icons.Rounded.Dns, pal.primary, "اختبار DNS", "معرفة أسرع خوادم DNS") { onOpen(ToolRoute.Dns) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ToolTile(Modifier.weight(1f), Icons.Rounded.Wifi, pal.blue, "إشارة الواي فاي", "قوة الإشارة") { onOpen(ToolRoute.WifiSignal) }
                ToolTile(Modifier.weight(1f), Icons.Rounded.DataUsage, pal.orange, "استهلاك البيانات", "ما استهلكه هاتفك") { onOpen(ToolRoute.DataUsage) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ToolTile(Modifier.weight(1f), Icons.Rounded.Schedule, pal.purple, "جدولة الحظر", "قفل تلقائي بالوقت") { onOpen(ToolRoute.Schedule) }
                ToolTile(Modifier.weight(1f), Icons.Rounded.BugReport, pal.red, "التشخيص", "فحص الاتصال بالروتر") { onOpen(ToolRoute.Diagnostics) }
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    @Composable
    private fun ToolTile(
        modifier: Modifier,
        icon: ImageVector,
        color: Color,
        title: String,
        subtitle: String,
        onClick: () -> Unit
    ) {
        val pal = LocalPalette.current
        AppCard(modifier = modifier, onClick = onClick) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IconTile(icon, color, size = 52)
                Text(title, color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = pal.muted, fontSize = 12.sp)
            }
        }
    }

    // ---------------- Speed test ----------------

    @Composable
    fun SpeedPage(onBack: () -> Unit) {
        val pal = LocalPalette.current
        val scope = rememberCoroutineScope()
        var running by remember { mutableStateOf(false) }
        var phase by remember { mutableStateOf("") }
        var liveMbps by remember { mutableStateOf<Double?>(null) }
        var pingMs by remember { mutableStateOf<Long?>(null) }
        var downMbps by remember { mutableStateOf<Double?>(null) }
        var upMbps by remember { mutableStateOf<Double?>(null) }
        var error by remember { mutableStateOf<String?>(null) }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PageHeader(title = "اختبار السرعة", subtitle = "قياس سرعة الإنترنت من هاتفك", onBack = onBack)
            AppCard {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconTile(Icons.Rounded.Speed, pal.green, size = 64)
                    Text(
                        when {
                            liveMbps != null -> "%.1f".format(liveMbps)
                            downMbps != null -> "%.1f".format(downMbps)
                            else -> "—"
                        },
                        color = pal.text, fontSize = 44.sp, fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (phase.isNotBlank()) phase else "Mbps — سرعة التحميل",
                        color = pal.muted, fontSize = 13.sp
                    )
                    if (running) CircularProgressIndicator(color = pal.primary)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ResultTile(Modifier.weight(1f), "Ping", pingMs?.let { "$it ms" } ?: "—")
                ResultTile(Modifier.weight(1f), "تحميل", downMbps?.let { "%.1f Mbps".format(it) } ?: "—")
                ResultTile(Modifier.weight(1f), "رفع", upMbps?.let { "%.1f Mbps".format(it) } ?: "—")
            }
            if (error != null) {
                Text(error ?: "", color = pal.red, fontSize = 13.sp)
            }
            PrimaryButton(
                text = if (running) "جاري الاختبار..." else "بدء الاختبار",
                icon = Icons.Rounded.PlayArrow,
                enabled = !running
            ) {
                running = true
                error = null
                pingMs = null; downMbps = null; upMbps = null; liveMbps = null
                scope.launch {
                    try {
                        phase = "قياس Ping..."
                        pingMs = measureHttpPing()
                        phase = "قياس سرعة التحميل..."
                        downMbps = measureDownload { liveMbps = it }
                        liveMbps = null
                        phase = "قياس سرعة الرفع..."
                        upMbps = measureUpload { liveMbps = it }
                        liveMbps = null
                        phase = "خلص الاختبار"
                    } catch (e: Exception) {
                        error = "فشل الاختبار — اتأكد إن النت شغال وحاول تاني. (${e.message ?: "خطأ"})"
                        phase = ""
                        liveMbps = null
                    }
                    running = false
                }
            }
            Text(
                "القياس بيتم على خوادم Cloudflare من هاتفك، والنتيجة بتتأثر بقوة إشارة الواي فاي وبعدك عن الروتر.",
                color = pal.muted, fontSize = 12.sp
            )
        }
    }

    @Composable
    private fun ResultTile(modifier: Modifier, label: String, value: String) {
        val pal = LocalPalette.current
        AppCard(modifier = modifier) {
            Column(
                Modifier.fillMaxWidth().padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(label, color = pal.muted, fontSize = 12.sp)
                Text(value, color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    private val speedClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private suspend fun measureHttpPing(): Long = withContext(Dispatchers.IO) {
        var best = Long.MAX_VALUE
        repeat(3) {
            val start = System.nanoTime()
            val req = Request.Builder().url("https://speed.cloudflare.com/__down?bytes=0").build()
            speedClient.newCall(req).execute().use { it.body?.bytes() }
            val ms = (System.nanoTime() - start) / 1_000_000
            if (ms < best) best = ms
        }
        best
    }

    private suspend fun measureDownload(onLive: (Double) -> Unit): Double = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://speed.cloudflare.com/__down?bytes=25000000")
            .build()
        speedClient.newCall(req).execute().use { resp ->
            val body = resp.body ?: throw IllegalStateException("مفيش رد")
            val input = body.byteStream()
            val buffer = ByteArray(64 * 1024)
            var total = 0L
            val start = System.nanoTime()
            var lastReport = start
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                val now = System.nanoTime()
                val elapsedSec = (now - start) / 1e9
                if (now - lastReport > 250_000_000L && elapsedSec > 0.3) {
                    lastReport = now
                    withContext(Dispatchers.Main) { onLive(total * 8.0 / elapsedSec / 1e6) }
                }
                if (elapsedSec > 12.0) break
            }
            val elapsedSec = max((System.nanoTime() - start) / 1e9, 0.001)
            total * 8.0 / elapsedSec / 1e6
        }
    }

    private suspend fun measureUpload(onLive: (Double) -> Unit): Double = withContext(Dispatchers.IO) {
        val totalBytes = 10_000_000L
        var sent = 0L
        val start = System.nanoTime()
        val body = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaType()
            override fun contentLength() = totalBytes
            override fun writeTo(sink: BufferedSink) {
                val chunk = ByteArray(64 * 1024)
                var lastReport = System.nanoTime()
                while (sent < totalBytes) {
                    val n = minOf(chunk.size.toLong(), totalBytes - sent).toInt()
                    sink.write(chunk, 0, n)
                    sent += n
                    val now = System.nanoTime()
                    val elapsedSec = (now - start) / 1e9
                    if (now - lastReport > 250_000_000L && elapsedSec > 0.3) {
                        lastReport = now
                        val mbps = sent * 8.0 / elapsedSec / 1e6
                        // writeTo runs on OkHttp's thread; hop to Main via a
                        // fire-and-forget is overkill — the callback only
                        // writes Compose state, which is thread-safe here.
                        onLive(mbps)
                    }
                }
            }
        }
        val req = Request.Builder().url("https://speed.cloudflare.com/__up").post(body).build()
        speedClient.newCall(req).execute().use { it.body?.bytes() }
        val elapsedSec = max((System.nanoTime() - start) / 1e9, 0.001)
        sent * 8.0 / elapsedSec / 1e6
    }

    // ---------------- Ping ----------------

    @Composable
    fun PingPage(onBack: () -> Unit) {
        val pal = LocalPalette.current
        val scope = rememberCoroutineScope()
        val presets = listOf(
            "Google DNS" to "8.8.8.8",
            "Cloudflare" to "1.1.1.1",
            "Google" to "google.com"
        )
        var selected by remember { mutableStateOf(presets[0]) }
        var custom by remember { mutableStateOf("") }
        var running by remember { mutableStateOf(false) }
        var result by remember { mutableStateOf<String?>(null) }
        var error by remember { mutableStateOf<String?>(null) }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PageHeader(title = "اختبار Ping", subtitle = "اختبار وقت الاستجابة", onBack = onBack)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = selected == preset && custom.isBlank(),
                        onClick = { selected = preset; custom = "" },
                        label = { Text("${preset.first}\n${preset.second}", fontSize = 12.sp) }
                    )
                }
            }
            ModernTextField(
                value = custom,
                onValueChange = { custom = it },
                label = "أو اكتب عنوان مخصص (مثال: 192.168.1.1)"
            )
            AppCard {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconTile(Icons.Rounded.NetworkPing, pal.blue, size = 60)
                    Text(
                        result ?: "اضغط بدء الاختبار لقياس وقت الاستجابة",
                        color = if (result != null) pal.text else pal.muted,
                        fontSize = if (result != null) 17.sp else 14.sp,
                        fontWeight = if (result != null) FontWeight.Bold else FontWeight.Normal
                    )
                    if (running) CircularProgressIndicator(color = pal.primary)
                    if (error != null) Text(error ?: "", color = pal.red, fontSize = 13.sp)
                }
            }
            PrimaryButton(
                text = if (running) "جاري الاختبار..." else "بدء الاختبار",
                icon = Icons.Rounded.PlayArrow,
                enabled = !running
            ) {
                val host = custom.trim().ifBlank { selected.second }
                running = true
                error = null
                result = null
                scope.launch {
                    val times = runPing(host)
                    running = false
                    if (times.isEmpty()) {
                        error = "مفيش رد من $host — ممكن يكون مش بيرد على Ping أو العنوان غلط."
                    } else {
                        result = "المتوسط: %.0f ms — الأقل: %.0f — الأعلى: %.0f (%d رد)"
                            .format(times.average(), times.min(), times.max(), times.size)
                    }
                }
            }
        }
    }

    private suspend fun runPing(host: String): List<Double> = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("/system/bin/ping", "-c", "4", "-W", "2", host)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText()
            process.waitFor()
            Regex("""time[=<]([\d.]+)\s*ms""").findAll(output)
                .mapNotNull { it.groupValues[1].toDoubleOrNull() }
                .toList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // ---------------- DNS test ----------------

    private data class DnsServer(val name: String, val ip: String)
    private data class DnsResult(val server: DnsServer, val ms: Long?)

    private val dnsServers = listOf(
        DnsServer("Google (Primary)", "8.8.8.8"),
        DnsServer("Google (Secondary)", "8.8.4.4"),
        DnsServer("Cloudflare (Primary)", "1.1.1.1"),
        DnsServer("Cloudflare (Secondary)", "1.0.0.1"),
        DnsServer("OpenDNS (Primary)", "208.67.222.222"),
        DnsServer("OpenDNS (Secondary)", "208.67.220.220"),
        DnsServer("CleanBrowsing (Primary)", "185.228.168.168"),
        DnsServer("CleanBrowsing (Secondary)", "185.228.169.168"),
        DnsServer("AdGuard (Primary)", "94.140.14.14"),
        DnsServer("AdGuard (Secondary)", "94.140.15.15"),
        DnsServer("Quad9 (Primary)", "9.9.9.9"),
        DnsServer("Quad9 (Secondary)", "149.112.112.112"),
        DnsServer("Yandex (Primary)", "77.88.8.8"),
        DnsServer("Yandex (Secondary)", "77.88.8.1")
    )

    @Composable
    fun DnsPage(onBack: () -> Unit) {
        val pal = LocalPalette.current
        val scope = rememberCoroutineScope()
        var running by remember { mutableStateOf(false) }
        var results by remember { mutableStateOf<List<DnsResult>>(emptyList()) }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PageHeader(title = "اختبار DNS", subtitle = "اضغط بدء لاختبار خوادم DNS ومعرفة الأسرع", onBack = onBack)
            PrimaryButton(
                text = if (running) "جاري الاختبار..." else "بدء الاختبار",
                icon = Icons.Rounded.PlayArrow,
                enabled = !running
            ) {
                running = true
                results = emptyList()
                scope.launch {
                    results = testDnsServers()
                    running = false
                }
            }
            if (running) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) { CircularProgressIndicator(color = pal.primary) }
            }
            val fastest = results.firstOrNull { it.ms != null }
            if (fastest != null) {
                AppCard {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconTile(Icons.Rounded.EmojiEvents, pal.green, size = 56)
                        Column {
                            Text("أسرع DNS", color = pal.muted, fontSize = 12.sp)
                            Text(fastest.server.name, color = pal.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("${fastest.ms} ms • ${fastest.server.ip}", color = pal.muted, fontSize = 13.sp)
                        }
                    }
                }
            }
            if (results.isNotEmpty()) {
                SectionTitle("النتائج")
                val maxMs = results.mapNotNull { it.ms }.maxOrNull()?.toFloat() ?: 1f
                AppCard {
                    Column(Modifier.padding(vertical = 6.dp)) {
                        results.forEachIndexed { index, r ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    Modifier.size(28.dp).clip(CircleShape)
                                        .background(if (index == 0 && r.ms != null) pal.primaryContainer else pal.elevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${index + 1}", color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(r.server.name, color = pal.text, fontSize = 14.sp)
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        Modifier.fillMaxWidth().height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)).background(pal.elevated)
                                    ) {
                                        if (r.ms != null) {
                                            Box(
                                                Modifier.fillMaxWidth(r.ms / maxMs).height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(if (r.ms <= 70) pal.blue else pal.orange)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    r.ms?.let { "$it ms" } ?: "مفيش رد",
                                    color = if (r.ms == null) pal.red else pal.blue,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (index < results.lastIndex) {
                                HorizontalDivider(color = pal.border, modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun testDnsServers(): List<DnsResult> = coroutineScope {
        dnsServers.map { server ->
            async(Dispatchers.IO) { DnsResult(server, measureDns(server.ip)) }
        }.awaitAll()
            .sortedWith(compareBy(nullsLast()) { it.ms })
    }

    private fun measureDns(serverIp: String): Long? {
        var best: Long? = null
        repeat(2) {
            val ms = dnsQueryOnce(serverIp)
            if (ms != null && (best == null || ms < best!!)) best = ms
        }
        return best
    }

    private fun dnsQueryOnce(serverIp: String): Long? {
        return try {
            val id = Random.nextInt(0, 65536)
            val query = buildDnsQuery(id, "example.com")
            DatagramSocket().use { socket ->
                socket.soTimeout = 2000
                val address = InetAddress.getByName(serverIp)
                val start = System.nanoTime()
                socket.send(DatagramPacket(query, query.size, address, 53))
                val buffer = ByteArray(512)
                val response = DatagramPacket(buffer, buffer.size)
                socket.receive(response)
                val ms = (System.nanoTime() - start) / 1_000_000
                // Verify it is a response to our query id.
                val respId = ((buffer[0].toInt() and 0xFF) shl 8) or (buffer[1].toInt() and 0xFF)
                if (respId == id) ms else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun buildDnsQuery(id: Int, host: String): ByteArray {
        val out = mutableListOf<Byte>()
        fun add16(v: Int) {
            out.add((v shr 8).toByte())
            out.add(v.toByte())
        }
        add16(id)
        add16(0x0100) // standard query, recursion desired
        add16(1)      // QDCOUNT
        add16(0)      // ANCOUNT
        add16(0)      // NSCOUNT
        add16(0)      // ARCOUNT
        host.split(".").forEach { label ->
            out.add(label.length.toByte())
            label.forEach { out.add(it.code.toByte()) }
        }
        out.add(0)
        add16(1) // QTYPE A
        add16(1) // QCLASS IN
        return out.toByteArray()
    }

    // ---------------- Wi-Fi signal ----------------

    @Composable
    fun WifiPage(onBack: () -> Unit) {
        val pal = LocalPalette.current
        val context = LocalContext.current
        var refreshKey by remember { mutableIntStateOf(0) }
        val info = remember(refreshKey) { readWifiInfo(context) }
        val locationLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { refreshKey++ }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PageHeader(
                title = "إشارة الواي فاي",
                subtitle = "قوة إشارة الشبكة اللي هاتفك متصل بيها",
                onBack = onBack,
                actionIcon = Icons.Rounded.Refresh,
                onActionClick = { refreshKey++ }
            )
            AppCard {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconTile(Icons.Rounded.Wifi, pal.blue, size = 64)
                    if (info == null) {
                        Text("الهاتف مش متصل بواي فاي دلوقتي", color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("اتصل بشبكة البيت وحاول تاني.", color = pal.muted, fontSize = 13.sp)
                    } else {
                        Text(info.ssid ?: "اسم الشبكة مخفي", color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("${info.rssi} dBm — ${signalLabel(info.rssi)}", color = pal.primary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        // Signal bar: -100 dBm (empty) .. -40 dBm (full).
                        val fraction = ((info.rssi + 100) / 60f).coerceIn(0f, 1f)
                        Box(
                            Modifier.fillMaxWidth().height(10.dp)
                                .clip(RoundedCornerShape(5.dp)).background(pal.elevated)
                        ) {
                            Box(
                                Modifier.fillMaxWidth(fraction).height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        when {
                                            info.rssi >= -60 -> pal.green
                                            info.rssi >= -75 -> pal.orange
                                            else -> pal.red
                                        }
                                    )
                            )
                        }
                    }
                }
            }
            if (info != null) {
                AppCard {
                    Column(Modifier.padding(vertical = 6.dp)) {
                        InfoRow("سرعة الرابط", "${info.linkSpeedMbps} Mbps")
                        HorizontalDivider(color = pal.border, modifier = Modifier.padding(horizontal = 16.dp))
                        InfoRow("التردد", "${info.frequencyMhz} MHz (${if (info.frequencyMhz > 4000) "5 GHz" else "2.4 GHz"})")
                        HorizontalDivider(color = pal.border, modifier = Modifier.padding(horizontal = 16.dp))
                        InfoRow("قوة الإشارة", "${info.rssi} dBm")
                    }
                }
                if (info.ssid == null) {
                    PrimaryButton(text = "إظهار اسم الشبكة (إذن الموقع)") {
                        locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                    Text(
                        "أندرويد بيخفي اسم الشبكة من التطبيقات من غير إذن موقع — الإذن بيستخدم هنا بس لعرض الاسم.",
                        color = pal.muted, fontSize = 12.sp
                    )
                }
            }
        }
    }

    @Composable
    private fun InfoRow(label: String, value: String) {
        val pal = LocalPalette.current
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = pal.muted, fontSize = 14.sp)
            Text(value, color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }

    private data class WifiInfo(val ssid: String?, val rssi: Int, val linkSpeedMbps: Int, val frequencyMhz: Int)

    @Suppress("DEPRECATION")
    private fun readWifiInfo(context: Context): WifiInfo? {
        return try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val ci = wm.connectionInfo ?: return null
            if (ci.networkId == -1 && ci.rssi == -127) return null
            val rawSsid = ci.ssid?.trim('"')
            val ssid = if (rawSsid.isNullOrBlank() || rawSsid == "<unknown ssid>") null else rawSsid
            WifiInfo(ssid, ci.rssi, ci.linkSpeed, ci.frequency)
        } catch (e: Exception) {
            null
        }
    }

    private fun signalLabel(rssi: Int): String = when {
        rssi >= -50 -> "ممتازة"
        rssi >= -60 -> "قوية"
        rssi >= -70 -> "كويسة"
        rssi >= -80 -> "ضعيفة"
        else -> "ضعيفة جدا"
    }

    // ---------------- Data usage ----------------

    @Composable
    fun DataUsagePage(onBack: () -> Unit) {
        val pal = LocalPalette.current
        val context = LocalContext.current
        var period by remember { mutableIntStateOf(0) } // 0 today, 1 week, 2 month
        var refreshKey by remember { mutableIntStateOf(0) }
        val granted = remember(refreshKey) { hasUsageAccess(context) }
        val usage = remember(period, refreshKey, granted) {
            if (granted) readUsage(context, period) else null
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PageHeader(
                title = "استهلاك البيانات",
                subtitle = "ما استهلكه هاتفك — مش أجهزة الشبكة",
                onBack = onBack,
                actionIcon = Icons.Rounded.Refresh,
                onActionClick = { refreshKey++ }
            )
            if (!granted) {
                AppCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconTile(Icons.Rounded.DataUsage, pal.orange, size = 56)
                        Text("محتاج إذن الوصول للاستخدام", color = pal.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "عشان التطبيق يعرض استهلاك هاتفك، فعّل «السماح بالوصول لبيانات الاستخدام» للتطبيق من الإعدادات، وبعدين ارجع هنا ودوس تحديث.",
                            color = pal.muted, fontSize = 13.sp
                        )
                        PrimaryButton(text = "فتح إعدادات الإذن") {
                            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("اليوم", "7 أيام", "هذا الشهر").forEachIndexed { index, label ->
                        FilterChip(
                            selected = period == index,
                            onClick = { period = index },
                            label = { Text(label) }
                        )
                    }
                }
                if (usage != null) {
                    val total = usage.wifiDown + usage.wifiUp + usage.mobileDown + usage.mobileUp
                    AppCard {
                        Column(
                            Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                val wifiTotal = usage.wifiDown + usage.wifiUp
                                val wifiFraction = if (total > 0) wifiTotal.toFloat() / total else 0f
                                Canvas(Modifier.size(170.dp)) {
                                    val stroke = Stroke(width = 26f, cap = StrokeCap.Round)
                                    drawArc(
                                        color = pal.elevated,
                                        startAngle = -90f, sweepAngle = 360f,
                                        useCenter = false, style = stroke
                                    )
                                    if (wifiFraction > 0f) {
                                        drawArc(
                                            color = pal.blue,
                                            startAngle = -90f, sweepAngle = 360f * wifiFraction,
                                            useCenter = false, style = stroke
                                        )
                                    }
                                    if (wifiFraction < 1f && total > 0) {
                                        drawArc(
                                            color = pal.orange,
                                            startAngle = -90f + 360f * wifiFraction,
                                            sweepAngle = 360f * (1f - wifiFraction),
                                            useCenter = false, style = stroke
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(fmtBytes(total), color = pal.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                    Text("إجمالي الاستهلاك", color = pal.muted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    AppCard {
                        Column(Modifier.padding(vertical = 6.dp)) {
                            UsageRow(
                                "واي فاي", pal.blue,
                                usage.wifiDown + usage.wifiUp,
                                "تحميل: ${fmtBytes(usage.wifiDown)} • رفع: ${fmtBytes(usage.wifiUp)}"
                            )
                            HorizontalDivider(color = pal.border, modifier = Modifier.padding(horizontal = 16.dp))
                            UsageRow(
                                "بيانات الموبايل", pal.orange,
                                usage.mobileDown + usage.mobileUp,
                                "تحميل: ${fmtBytes(usage.mobileDown)} • رفع: ${fmtBytes(usage.mobileUp)}"
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun UsageRow(label: String, color: Color, total: Long, detail: String) {
        val pal = LocalPalette.current
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(color))
            Column(Modifier.weight(1f)) {
                Text(label, color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(detail, color = pal.muted, fontSize = 12.sp)
            }
            Text(fmtBytes(total), color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }

    private data class UsageTotals(
        val wifiDown: Long, val wifiUp: Long,
        val mobileDown: Long, val mobileUp: Long
    )

    private fun hasUsageAccess(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            @Suppress("DEPRECATION")
            val mode = appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
            mode == AppOpsManager.MODE_ALLOWED
        } catch (e: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun readUsage(context: Context, period: Int): UsageTotals {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = when (period) {
            1 -> cal.timeInMillis - 6L * 24 * 60 * 60 * 1000
            2 -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis
            }
            else -> cal.timeInMillis
        }
        val manager = context.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager
        fun totals(networkType: Int): Pair<Long, Long> {
            return try {
                val bucket: NetworkStats.Bucket =
                    manager.querySummaryForDevice(networkType, null, start, now)
                bucket.rxBytes to bucket.txBytes
            } catch (e: Exception) {
                0L to 0L
            }
        }
        val (wifiDown, wifiUp) = totals(ConnectivityManager.TYPE_WIFI)
        val (mobileDown, mobileUp) = totals(ConnectivityManager.TYPE_MOBILE)
        return UsageTotals(wifiDown, wifiUp, mobileDown, mobileUp)
    }
}
