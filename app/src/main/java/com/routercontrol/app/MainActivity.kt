package com.routercontrol.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.routercontrol.app.ui.DarkPalette
import com.routercontrol.app.ui.FloatingNav
import com.routercontrol.app.ui.LightPalette
import com.routercontrol.app.ui.LocalPalette
import com.routercontrol.app.ui.RouterViewModel
import com.routercontrol.app.ui.Screens
import com.routercontrol.app.ui.ToolRoute
import kotlinx.coroutines.launch

// v1.12.0: "راوتري"-style menus in light + dark + follow-system (user's
// choice). Theme mode persists in DataStore ("light" / "dark" / "system").
// The launcher icon is NOT changed.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: RouterViewModel = viewModel()
            val state by vm.state.collectAsState()
            var unlocked by remember { mutableStateOf(false) }
            val dark = when (state.themeMode) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }
            val pal = if (dark) DarkPalette else LightPalette
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalPalette provides pal
            ) {
                MaterialTheme(
                    colorScheme = if (dark) {
                        darkColorScheme(
                            primary = pal.primary,
                            secondary = pal.blue,
                            background = pal.bgBottom,
                            surface = pal.card,
                            onPrimary = pal.onPrimary,
                            onBackground = pal.text,
                            onSurface = pal.text
                        )
                    } else {
                        lightColorScheme(
                            primary = pal.primary,
                            secondary = pal.blue,
                            background = pal.bgBottom,
                            surface = pal.card,
                            onPrimary = pal.onPrimary,
                            onBackground = pal.text,
                            onSurface = pal.text
                        )
                    }
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(pal.bgTop, pal.bgBottom)))
                    ) {
                        if (state.pinSet && !unlocked) {
                            PinScreen(vm) { unlocked = true }
                        } else {
                            AppShell(vm, dark)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinScreen(vm: RouterViewModel, onUnlock: () -> Unit) {
    val pal = LocalPalette.current
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var isSetup by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isSetup = !vm.isPinSet()
    }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            if (isSetup) "عيّن رقم سري للتطبيق" else "اكتب الرقم السري",
            color = pal.text, fontSize = 24.sp, fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "4 أرقام — عشان العيال ما يفتحوش التطبيق ويفكّوا الحظر بنفسهم",
            color = pal.muted, fontSize = 14.sp
        )
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin = it },
            label = { Text("الرقم السري (4 أرقام)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = pal.primary,
                unfocusedBorderColor = pal.border,
                focusedLabelColor = pal.primary,
                unfocusedLabelColor = pal.muted,
                focusedTextColor = pal.text,
                unfocusedTextColor = pal.text,
                focusedContainerColor = pal.card,
                unfocusedContainerColor = pal.card
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error ?: "", color = pal.red)
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (pin.length != 4) {
                    error = "الرقم السري لازم يكون 4 أرقام"
                    return@Button
                }
                scope.launch {
                    if (isSetup) {
                        vm.setPin(pin)
                        onUnlock()
                    } else if (vm.checkPin(pin)) {
                        onUnlock()
                    } else {
                        error = "الرقم غلط — حاول تاني"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = pal.primary,
                contentColor = pal.onPrimary
            )
        ) { Text(if (isSetup) "حفظ وفتح" else "فتح", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(12.dp))
        Text(
            "لو نسيت الرقم: امسح بيانات التطبيق من إعدادات الموبايل (هيتمسح معاها إعدادات الروتر المحفوظة).",
            color = pal.muted, fontSize = 12.sp
        )
    }
}

@Composable
private fun AppShell(vm: RouterViewModel, dark: Boolean) {
    val pal = LocalPalette.current
    val state by vm.state.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var toolRoute by remember { mutableStateOf(ToolRoute.Grid) }

    // System back: tool sub-page -> tools grid; other tabs -> home.
    BackHandler(enabled = tab == 3 && toolRoute != ToolRoute.Grid) {
        toolRoute = ToolRoute.Grid
    }
    BackHandler(enabled = tab != 0 && !(tab == 3 && toolRoute != ToolRoute.Grid)) {
        tab = 0
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            FloatingNav(
                selectedIndex = tab,
                deviceCount = state.devices.size,
                onSelect = { tab = it }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp)
        ) {
            if (state.message != null) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = pal.bannerBg)
                ) {
                    Text(
                        state.message ?: "",
                        color = pal.bannerText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            when (tab) {
                1 -> Screens.RulesPage(vm)
                2 -> Screens.OnlinePage(vm)
                3 -> Screens.ToolsPage(vm, toolRoute) { toolRoute = it }
                4 -> Screens.SettingsPage(vm, onOpenDiagnostics = {
                    tab = 3
                    toolRoute = ToolRoute.Diagnostics
                })
                else -> Screens.HomePage(
                    vm = vm,
                    dark = dark,
                    onToggleTheme = { vm.setThemeMode(if (dark) "light" else "dark") },
                    onNavigate = { targetTab, route ->
                        tab = targetTab
                        if (route != null) toolRoute = route
                    }
                )
            }
        }
    }
}
