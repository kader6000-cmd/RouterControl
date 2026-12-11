package com.routercontrol.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.routercontrol.app.BuildConfig
import com.routercontrol.app.data.RouterDevice
import com.routercontrol.app.data.RuleSchedule
import kotlinx.coroutines.launch

// v1.12.0: light + dark + follow-system. The Fb* names are kept from the
// older themes so the screens below did not need rewriting; they now read
// the active Palette (NeonTheme.kt) at composition time.
private val FbBlue: Color @Composable get() = LocalPalette.current.primary
private val FbCard: Color @Composable get() = LocalPalette.current.card
private val FbText: Color @Composable get() = LocalPalette.current.text
private val FbMuted: Color @Composable get() = LocalPalette.current.muted
private val FbWarn: Color @Composable get() = LocalPalette.current.amber
private val FbRed: Color @Composable get() = LocalPalette.current.red
private val FbGreen: Color @Composable get() = LocalPalette.current.green
private val FbBorder: Color @Composable get() = LocalPalette.current.border
private val FbElevated: Color @Composable get() = LocalPalette.current.elevated
private val FbOrange: Color @Composable get() = LocalPalette.current.orange
private val FbDiagOk: Color @Composable get() = LocalPalette.current.diagOkBg
private val FbDiagBad: Color @Composable get() = LocalPalette.current.diagBadBg

private fun fmtMinutes(min: Int): String = "%02d:%02d".format(min / 60, min % 60)

private fun parseHHMM(s: String): Int? {
    val parts = s.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

object Screens {

    @Composable
    fun RulesPage(vm: RouterViewModel) {
        val state by vm.state.collectAsState()
        // Whole page scrolls (v1.10.0): header + rule list in one LazyColumn,
        // so nothing is cut off at the bottom on small screens.
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { PageHeader(title = "القواعد", subtitle = "حظر وسماح الأجهزة — التحكم الأبوي") }
            item {
                RouterHeroCard(
                    routerModel = "ZTE H288A",
                    routerIp = state.settings.host,
                    blockedCount = state.rules.count { it.enabled },
                    totalCount = state.rules.size,
                    connected = state.connected,
                    deviceCount = state.devices.size,
                    onRefreshClick = { vm.refreshAll() }
                )
            }
            item { SleepModeBanner(onClick = { vm.blockAll() }) }
            item {
                Text(
                    "On = القاعدة شغالة = الجهاز محظور طول اليوم. Off = الجهاز مفتوح.",
                    color = FbMuted, fontSize = 12.sp
                )
            }
            item {
                Text(
                    "لو ظهرت علامة (لم يؤكد الروتر) جنب قاعدة، يبقى التغيير اتحفظ محليا بس — شوف صفحة التشخيص.",
                    color = FbWarn, fontSize = 12.sp
                )
            }
            if (state.loading) {
                item { CircularProgressIndicator() }
            }
            items(state.rules, key = { it.name }) { rule ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, FbBorder), colors = CardDefaults.cardColors(containerColor = FbCard)) {
                    Column(Modifier.padding(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (rule.enabled) FbRed.copy(alpha = 0.14f)
                                            else FbBlue.copy(alpha = 0.14f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconForDeviceName(rule.name),
                                        contentDescription = null,
                                        tint = if (rule.enabled) FbRed else FbBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(rule.name, color = FbText, fontSize = 16.sp)
                                    Text(
                                        if (rule.mac.isBlank()) "مش مربوط بجهاز — اربطه من صفحة مين أونلاين"
                                        else "MAC: ${rule.mac}",
                                        color = FbMuted, fontSize = 12.sp
                                    )
                                    if (rule.pendingSync) {
                                        Text("لم يؤكد الروتر بعد", color = FbWarn, fontSize = 12.sp)
                                    }
                                }
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { vm.toggleRule(rule) }
                            )
                        }
                        if (!rule.enabled) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("افتح مؤقتا:", color = FbMuted, fontSize = 13.sp)
                                Button(onClick = { vm.openTemporarily(rule, 30) }) { Text("30 دقيقة") }
                                Button(onClick = { vm.openTemporarily(rule, 60) }) { Text("ساعة") }
                            }
                            Text("هيتقفل لوحده بعد ما الوقت يخلص.", color = FbMuted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun OnlinePage(vm: RouterViewModel) {
        val state by vm.state.collectAsState()
        var linkDevice by remember { mutableStateOf<RouterDevice?>(null) }
        // Whole page scrolls (v1.10.0): header + device list in one LazyColumn.
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                ScreenHeader(
                    title = "الأجهزة",
                    subtitle = "مين أونلاين — ZTE H288A — ${state.settings.host}",
                    actionIcon = Icons.Rounded.Refresh,
                    onActionClick = { vm.refreshAll() }
                )
            }
            item {
                Text(
                    "الأجهزة المتصلة دلوقتي بالروتر (واي فاي + سلك). دوس حظر على أي جهاز، ولو ليه قاعدة هيتقلب زرارها، ولو جديد هيتعمل له قاعدة حظر جديدة.",
                    color = FbMuted, fontSize = 12.sp
                )
            }
            if (state.loading) item { CircularProgressIndicator() }
            if (state.devices.isEmpty() && !state.loading) {
                item {
                    Text("مفيش أجهزة ظاهرة — دوس تحديث، واتأكد إنك متصل بواي فاي البيت.", color = FbMuted)
                }
            }
            items(state.devices, key = { it.mac }) { device ->
                    val linked = state.rules.firstOrNull { it.mac.equals(device.mac, ignoreCase = true) }
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, FbBorder), colors = CardDefaults.cardColors(containerColor = FbCard)) {
                        Column(Modifier.padding(10.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (linked?.enabled == true) FbRed.copy(alpha = 0.14f)
                                                else FbBlue.copy(alpha = 0.14f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconForDeviceName(device.name),
                                            contentDescription = null,
                                            tint = if (linked?.enabled == true) FbRed else FbBlue,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(device.name, color = FbText, fontSize = 15.sp)
                                        Text(
                                            "${device.networkType} — ${device.ip.ifBlank { "من غير IP" }}",
                                            color = FbMuted, fontSize = 12.sp
                                        )
                                        Text(device.mac, color = FbMuted, fontSize = 12.sp)
                                    if (linked != null) {
                                        // A rule the router never confirmed (pendingSync) is
                                        // only blocked locally — say so, and let the user
                                        // retry Block instead of showing a red "blocked".
                                        val stateText = when {
                                            linked.enabled && linked.pendingSync -> "محظور محليا بس — الروتر مأكدش، دوس حظر تاني"
                                            linked.enabled -> "محظور"
                                            else -> "مفتوح"
                                        }
                                        val stateColor = when {
                                            linked.enabled && linked.pendingSync -> FbOrange
                                            linked.enabled -> FbRed
                                            else -> FbGreen
                                        }
                                        Text(
                                            "مربوط بقاعدة: ${linked.name} — $stateText",
                                            color = stateColor,
                                            fontSize = 12.sp
                                        )
                                    }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Button(
                                        onClick = { vm.blockDevice(device) },
                                        // Keep Block enabled while the rule is only
                                        // blocked locally (pendingSync): the router
                                        // never confirmed it, so the user must be
                                        // able to retry from this page.
                                        enabled = linked == null || !linked.enabled || linked.pendingSync,
                                        colors = ButtonDefaults.buttonColors(containerColor = FbRed)
                                    ) { Text("حظر") }
                                    Spacer(Modifier.height(6.dp))
                                    Button(
                                        onClick = { vm.unblockDevice(device) },
                                        enabled = linked?.enabled == true,
                                        colors = ButtonDefaults.buttonColors(containerColor = FbGreen)
                                    ) { Text("سماح") }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            TextButton(onClick = { linkDevice = device }) {
                                Text("ربط الجهاز ده بقاعدة موجودة", color = FbBlue, fontSize = 12.sp)
                            }
                        }
                    }
                }
        }
        val target = linkDevice
        if (target != null) {
            AlertDialog(
                onDismissRequest = { linkDevice = null },
                title = { Text("اربط ${target.name} بقاعدة") },
                text = {
                    Column {
                        state.rules.forEach { rule ->
                            TextButton(
                                onClick = {
                                    vm.linkRuleToMac(rule.name, target.mac)
                                    linkDevice = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(rule.name, modifier = Modifier.fillMaxWidth()) }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { linkDevice = null }) { Text("إلغاء") }
                }
            )
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    fun SchedulePage(vm: RouterViewModel, onBack: (() -> Unit)? = null) {
        val state by vm.state.collectAsState()
        var selectedRule by remember { mutableStateOf(state.rules.firstOrNull()?.name ?: "") }
        var startText by remember { mutableStateOf("23:00") }
        var endText by remember { mutableStateOf("07:00") }
        var daysPreset by remember { mutableStateOf(0x7F) }
        var enabled by remember { mutableStateOf(true) }
        // Whole form scrolls (v1.10.0): form + saved list in one LazyColumn,
        // so the save button is never cut off at the bottom.
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { PageHeader(title = "جدولة الحظر", subtitle = "قفل تلقائي بالوقت", onBack = onBack) }
            item {
                Text(
                    "مثال: اقفل جهاز أحمد كل يوم من 11 بالليل لـ 7 الصبح. الجدولة بتتنفذ من التطبيق كل ربع ساعة وانت على واي فاي البيت.",
                    color = FbMuted, fontSize = 12.sp
                )
            }
            item { Text("القاعدة:", color = FbText) }
            item {
                // FlowRow: the 7 rule chips wrap to a second line instead of
                // overflowing off-screen (v1.10.0).
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.rules.forEach { rule ->
                        FilterChip(
                            selected = selectedRule == rule.name,
                            onClick = { selectedRule = rule.name },
                            label = { Text(rule.name, fontSize = 12.sp) }
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { startText = it },
                        label = { Text("من (23:00)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { endText = it },
                        label = { Text("إلى (07:00)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item { Text("الأيام:", color = FbText) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = daysPreset == 0x7F, onClick = { daysPreset = 0x7F }, label = { Text("كل يوم") })
                    FilterChip(selected = daysPreset == 0x1F, onClick = { daysPreset = 0x1F }, label = { Text("الأحد - الخميس") })
                    FilterChip(selected = daysPreset == 0x60, onClick = { daysPreset = 0x60 }, label = { Text("جمعة + سبت") })
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                    Spacer(Modifier.width(8.dp))
                    Text("الجدولة شغالة", color = FbText)
                }
            }
            item {
            Button(
                onClick = {
                    val start = parseHHMM(startText)
                    val end = parseHHMM(endText)
                    if (selectedRule.isBlank()) {
                        vm.setMessage("اختار قاعدة الأول")
                        return@Button
                    }
                    if (start == null || end == null) {
                        vm.setMessage("اكتب الوقت بالشكل ده: 23:00")
                        return@Button
                    }
                    vm.saveSchedule(RuleSchedule(selectedRule, enabled, start, end, daysPreset))
                },
                modifier = Modifier.fillMaxWidth()
                ) { Text("حفظ الجدولة") }
            }
            item { Text("الجداول المحفوظة:", color = FbText, fontSize = 15.sp) }
            items(state.schedules, key = { it.ruleName }) { s ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, FbBorder), colors = CardDefaults.cardColors(containerColor = FbCard)) {
                    Row(
                        Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${s.ruleName}: ${fmtMinutes(s.startMinutes)} - ${fmtMinutes(s.endMinutes)} " +
                                if (s.enabled) "(شغالة)" else "(واقفة)",
                            color = FbText
                        )
                        TextButton(onClick = { vm.deleteSchedule(s.ruleName) }) {
                            Text("مسح", color = FbRed)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun SettingsPage(vm: RouterViewModel, onOpenDiagnostics: () -> Unit = {}) {
        val state by vm.state.collectAsState()
        var host by remember { mutableStateOf(state.settings.host) }
        var username by remember { mutableStateOf(state.settings.username) }
        var password by remember { mutableStateOf(state.settings.password) }
        var useHttps by remember { mutableStateOf(state.settings.useHttps) }
        var parentalScript by remember { mutableStateOf(state.settings.parentalScript) }
        var pin by remember { mutableStateOf("") }
        val pinScope = rememberCoroutineScope()
        // Whole page scrolls (v1.10.0): the PIN section at the bottom was cut off.
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            PageHeader(title = "الإعدادات", subtitle = "الروتر والمظهر والرقم السري")
            Spacer(Modifier.height(12.dp))
            SectionTitle("المظهر")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.themeMode == "light",
                    onClick = { vm.setThemeMode("light") },
                    label = { Text("فاتح") },
                    leadingIcon = { Icon(Icons.Rounded.LightMode, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                FilterChip(
                    selected = state.themeMode == "dark",
                    onClick = { vm.setThemeMode("dark") },
                    label = { Text("ليلي") },
                    leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                FilterChip(
                    selected = state.themeMode == "system",
                    onClick = { vm.setThemeMode("system") },
                    label = { Text("حسب النظام") }
                )
            }
            Spacer(Modifier.height(16.dp))
            SectionTitle("إعدادات الروتر")
            Spacer(Modifier.height(8.dp))
            ModernTextField(
                value = host, onValueChange = { host = it },
                label = "عنوان الروتر (مثال: 192.168.1.1)"
            )
            Spacer(Modifier.height(8.dp))
            ModernTextField(
                value = username, onValueChange = { username = it },
                label = "اسم المستخدم"
            )
            Spacer(Modifier.height(8.dp))
            ModernTextField(
                value = password, onValueChange = { password = it },
                label = "باسورد الأدمن", isPassword = true
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = useHttps, onCheckedChange = { useHttps = it })
                Spacer(Modifier.width(8.dp))
                Text("استخدم https بدل http (الافتراضي http للروتر ده)", color = FbText, fontSize = 13.sp)
            }
            Spacer(Modifier.height(8.dp))
            ModernTextField(
                value = parentalScript, onValueChange = { parentalScript = it },
                label = "عنوان صفحة التحكم الأبوي (متقدم — سيبه فاضي لو مش عارفه)"
            )
            Text(
                "لو عرفت اسم السكربت الحقيقي من صفحة التشخيص أو من متصفح الكمبيوتر، اكتبه هنا ومش هتحتاج نسخة جديدة.",
                color = FbMuted, fontSize = 12.sp
            )
            Spacer(Modifier.height(8.dp))
            NeonGradientButton(
                text = "حفظ الإعدادات",
                icon = Icons.Rounded.Save,
                onClick = {
                    vm.saveSettings(
                        com.routercontrol.app.data.RouterSettings(
                            host = host.trim(), username = username.trim(),
                            password = password, useHttps = useHttps,
                            parentalScript = parentalScript.trim()
                        )
                    )
                }
            )
            Spacer(Modifier.height(16.dp))
            Text("الرقم السري للتطبيق", color = FbText, fontSize = 16.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin, onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin = it },
                    label = { Text("PIN جديد (4 أرقام)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    if (pin.length == 4) {
                        pinScope.launch {
                            vm.setPin(pin)
                            pin = ""
                            vm.setMessage("تم تغيير الرقم السري")
                        }
                    } else {
                        vm.setMessage("الـ PIN لازم يكون 4 أرقام")
                    }
                }) { Text("تغيير") }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "تنبيه مهم: الموبايلات اللي مفعّلة الـ MAC العشوائي (Private MAC) ممكن تهرب من الحظر، لأن الروتر بيحظر بالماك. ثبّت الماك من إعدادات الواي فاي على جهاز العيال (Use device MAC).",
                color = FbWarn, fontSize = 13.sp
            )
            Text(
                "التطبيق بيشتغل على واي فاي البيت بس، والباسورد محفوظ على موبايلك بس ومبيتبعتش لأي حد.",
                color = FbMuted, fontSize = 13.sp
            )
            Spacer(Modifier.height(16.dp))
            AppCard {
                MenuRow(
                    icon = Icons.Rounded.BugReport,
                    color = FbRed,
                    title = "التشخيص",
                    subtitle = "فحص الاتصال بالروتر ونسخ التقرير",
                    onClick = onOpenDiagnostics
                )
            }
            Spacer(Modifier.height(16.dp))
            SectionTitle("حول التطبيق")
            Spacer(Modifier.height(8.dp))
            AppCard {
                Column(Modifier.padding(16.dp)) {
                    Text("التحكم في الروتر", color = FbText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("تطوير: Abdelkader Ahmed", color = FbBlue, fontSize = 15.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "الإصدار: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        color = FbMuted, fontSize = 13.sp
                    )
                    Text("الروتر: ZTE ZXHN H288A — ${state.settings.host}", color = FbMuted, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "التطبيق بيتحكم في التحكم الأبوي للروتر من موبايلك: حظر وسماح للأجهزة، وجدولة تلقائية، ومزامنة مع صفحة الروتر.",
                        color = FbMuted, fontSize = 13.sp
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    @Composable
    fun DiagnosticsPage(vm: RouterViewModel, onBack: (() -> Unit)? = null) {
        val state by vm.state.collectAsState()
        val clipboard = LocalClipboardManager.current
        var copied by remember { mutableStateOf(false) }
        val diagnosticReport = remember(state.diagnostics, state.settings.host, state.settings.parentalScript, state.message) {
            buildString {
                appendLine("RouterControl - تقرير التشخيص")
                appendLine("الإصدار: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                appendLine("الراوتر: ${state.settings.host}")
                appendLine("عنوان التحكم الأبوي: ${state.settings.parentalScript.ifBlank { "غير مؤكد" }}")
                state.message?.let { appendLine("الحالة: $it") }
                appendLine("--------------------------------")
                state.diagnostics.forEachIndexed { index, entry ->
                    appendLine("${index + 1}. ${entry.label}")
                    appendLine("النتيجة: ${if (entry.ok) "نجاح" else "فشل/غير مؤكد"}")
                    appendLine(entry.detail)
                    appendLine("--------------------------------")
                }
                if (state.diagnostics.isEmpty()) appendLine("لا توجد نتائج تشخيص بعد. اضغط فحص عنوان التحكم الأبوي أولاً.")
            }
        }
        // Whole page scrolls (v1.10.0): header + results in one LazyColumn.
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onBack != null) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(42.dp).clip(androidx.compose.foundation.shape.CircleShape).background(FbCard)
                            ) {
                                Icon(
                                    Icons.Rounded.ArrowForward,
                                    contentDescription = "رجوع",
                                    tint = FbText
                                )
                            }
                        }
                        Column {
                            Text("التشخيص", color = FbText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Text("فحص الاتصال بالروتر", color = FbMuted, fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(onClick = {
                        clipboard.setText(AnnotatedString(diagnosticReport))
                        copied = true
                    }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ التشخيص")
                        Spacer(Modifier.width(6.dp))
                        Text(if (copied) "تم النسخ" else "نسخ التشخيص")
                    }
                }
            }
            item {
                Text(
                    "التشخيص يفحص صفحة الأجهزة والتحكم الأبوي، ويعرض كود initial_QueryAccessDeviceLink الذي تستخدمه واجهة الراوتر لجلب الأجهزة، حتى نحدد طلب API الحقيقي بدل تخمينه.",
                    color = FbMuted, fontSize = 12.sp
                )
            }
            item {
                Button(onClick = { vm.runDiagnostics() }, modifier = Modifier.fillMaxWidth()) {
                    Text("افحص عنوان التحكم الأبوي")
                }
            }
            if (state.loading) item { CircularProgressIndicator() }
            item {
                Text(
                    "العنوان المؤكد حاليا: ${state.settings.parentalScript.ifBlank { "لسه مش مؤكد" }}",
                    color = FbText, fontSize = 13.sp
                )
            }
            items(state.diagnostics, key = { it.label }) { d ->
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, FbBorder),
                    colors = CardDefaults.cardColors(
                        containerColor = if (d.ok) FbDiagOk else FbDiagBad
                    )
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Text(d.label, color = FbText, fontSize = 15.sp)
                        Text(d.detail, color = FbMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    /**
     * Home tab (v1.12.0): router card, quick tiles, sections list — the
     * reference app's home layout, wired to our real tabs/tools.
     * onNavigate(tab, toolRoute): tab 1 rules, 2 devices, 3 tools, 4 settings.
     */
    @Composable
    fun HomePage(
        vm: RouterViewModel,
        dark: Boolean,
        onToggleTheme: () -> Unit,
        onNavigate: (Int, ToolRoute?) -> Unit
    ) {
        val state by vm.state.collectAsState()
        val pal = LocalPalette.current
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                PageHeader(
                    title = "البيت",
                    subtitle = "التحكم في الروتر",
                    actionIcon = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    onActionClick = onToggleTheme
                )
            }
            item {
                RouterHeroCard(
                    routerModel = "ZTE H288A",
                    routerIp = state.settings.host,
                    blockedCount = state.rules.count { it.enabled },
                    totalCount = state.rules.size,
                    connected = state.connected,
                    deviceCount = state.devices.size,
                    onRefreshClick = { vm.refreshAll() }
                )
            }
            item { SleepModeBanner(onClick = { vm.blockAll() }) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(Modifier.weight(1f), Icons.Rounded.Shield, pal.red, "القواعد") { onNavigate(1, null) }
                    QuickTile(Modifier.weight(1f), Icons.Rounded.Devices, pal.purple, "الأجهزة") { onNavigate(2, null) }
                    QuickTile(Modifier.weight(1f), Icons.Rounded.Speed, pal.green, "السرعة") { onNavigate(3, ToolRoute.Speed) }
                    QuickTile(Modifier.weight(1f), Icons.Rounded.DataUsage, pal.orange, "الاستهلاك") { onNavigate(3, ToolRoute.DataUsage) }
                }
            }
            item { SectionTitle("الشبكة") }
            item {
                AppCard {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        MenuRow(Icons.Rounded.Devices, pal.purple, "الأجهزة المتصلة", "${state.devices.size} جهاز على الشبكة") { onNavigate(2, null) }
                        HorizontalDivider(color = pal.border, modifier = Modifier.padding(horizontal = 16.dp))
                        MenuRow(Icons.Rounded.Wifi, pal.blue, "إشارة الواي فاي", "قوة إشارة الشبكة") { onNavigate(3, ToolRoute.WifiSignal) }
                        HorizontalDivider(color = pal.border, modifier = Modifier.padding(horizontal = 16.dp))
                        MenuRow(Icons.Rounded.DataUsage, pal.orange, "استهلاك البيانات", "ما استهلكه هاتفك اليوم والأسبوع والشهر") { onNavigate(3, ToolRoute.DataUsage) }
                    }
                }
            }
            item { SectionTitle("الحماية والتحكم") }
            item {
                AppCard {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        MenuRow(Icons.Rounded.Shield, pal.red, "قواعد الحظر", "حظر وسماح كل جهاز") { onNavigate(1, null) }
                        HorizontalDivider(color = pal.border, modifier = Modifier.padding(horizontal = 16.dp))
                        MenuRow(Icons.Rounded.Schedule, pal.purple, "جدولة الحظر", "قفل تلقائي بالوقت") { onNavigate(3, ToolRoute.Schedule) }
                        HorizontalDivider(color = pal.border, modifier = Modifier.padding(horizontal = 16.dp))
                        MenuRow(Icons.Rounded.BugReport, pal.red, "التشخيص", "فحص الاتصال بالروتر") { onNavigate(3, ToolRoute.Diagnostics) }
                    }
                }
            }
            item { Spacer(Modifier.height(4.dp)) }
        }
    }

    @Composable
    private fun QuickTile(
        modifier: Modifier,
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        color: Color,
        label: String,
        onClick: () -> Unit
    ) {
        val pal = LocalPalette.current
        AppCard(modifier = modifier, onClick = onClick) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconTile(icon, color, size = 48)
                Text(label, color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    /** Tools tab (v1.12.0): grid + sub-pages; schedule and diagnostics live here too. */
    @Composable
    fun ToolsPage(vm: RouterViewModel, route: ToolRoute, onRouteChange: (ToolRoute) -> Unit) {
        when (route) {
            ToolRoute.Grid -> ToolsScreens.Grid(onOpen = onRouteChange)
            ToolRoute.Speed -> ToolsScreens.SpeedPage(onBack = { onRouteChange(ToolRoute.Grid) })
            ToolRoute.Ping -> ToolsScreens.PingPage(onBack = { onRouteChange(ToolRoute.Grid) })
            ToolRoute.Dns -> ToolsScreens.DnsPage(onBack = { onRouteChange(ToolRoute.Grid) })
            ToolRoute.WifiSignal -> ToolsScreens.WifiPage(onBack = { onRouteChange(ToolRoute.Grid) })
            ToolRoute.DataUsage -> ToolsScreens.DataUsagePage(onBack = { onRouteChange(ToolRoute.Grid) })
            ToolRoute.Schedule -> SchedulePage(vm, onBack = { onRouteChange(ToolRoute.Grid) })
            ToolRoute.Diagnostics -> DiagnosticsPage(vm, onBack = { onRouteChange(ToolRoute.Grid) })
        }
    }
}
