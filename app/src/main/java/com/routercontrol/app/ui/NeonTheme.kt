package com.routercontrol.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// v1.12.0 reskin: the "راوتري"-style menus the user asked for — mint/teal
// tinted background, big white rounded cards, colored icon tiles, big bold
// Arabic titles, floating pill bottom nav — in BOTH light and dark, plus
// follow-system (his choice 2026-12-11). Only the look changed; every
// working feature (rules sync/toggle, Block/Allow, schedule, PIN,
// diagnostics) is untouched. Launcher icon unchanged.

data class Palette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val card: Color,
    val elevated: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val red: Color,
    val green: Color,
    val amber: Color,
    val blue: Color,
    val purple: Color,
    val orange: Color,
    val bannerBg: Color,
    val bannerText: Color,
    val diagOkBg: Color,
    val diagBadBg: Color
)

val LightPalette = Palette(
    isDark = false,
    bgTop = Color(0xFFD7ECE5),
    bgBottom = Color(0xFFEFF4F4),
    card = Color.White,
    elevated = Color(0xFFF1F7F4),
    text = Color(0xFF10222B),
    muted = Color(0xFF5F7280),
    border = Color(0xFFE0ECE7),
    primary = Color(0xFF0E7C6B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F0E8),
    red = Color(0xFFD93636),
    green = Color(0xFF1E9E6A),
    amber = Color(0xFFB7791F),
    blue = Color(0xFF2D7FF9),
    purple = Color(0xFF7C4DFF),
    orange = Color(0xFFF08A1D),
    bannerBg = Color(0xFFE1F2EB),
    bannerText = Color(0xFF0A5F52),
    diagOkBg = Color(0xFFE4F4EA),
    diagBadBg = Color(0xFFFDECEA)
)

val DarkPalette = Palette(
    isDark = true,
    bgTop = Color(0xFF0E1A17),
    bgBottom = Color(0xFF0A0F14),
    card = Color(0xFF182420),
    elevated = Color(0xFF1F2E29),
    text = Color(0xFFF2F7F5),
    muted = Color(0xFF9DB4AB),
    border = Color(0xFF26362F),
    primary = Color(0xFF2FBF9B),
    onPrimary = Color(0xFF04241C),
    primaryContainer = Color(0xFF123B31),
    red = Color(0xFFFF6B6B),
    green = Color(0xFF3DDC97),
    amber = Color(0xFFFFB74D),
    blue = Color(0xFF5EA8FF),
    purple = Color(0xFFB388FF),
    orange = Color(0xFFFFAB5C),
    bannerBg = Color(0xFF123B31),
    bannerText = Color(0xFF7FE7C4),
    diagOkBg = Color(0xFF14301F),
    diagBadBg = Color(0xFF3A1E22)
)

val LocalPalette = compositionLocalOf { LightPalette }

/** Device icon by rule/device name (the real rules carry no device type). */
fun iconForDeviceName(name: String): ImageVector {
    val n = name.lowercase()
    return when {
        n.contains("tv") || n.contains("تلفزيون") -> Icons.Rounded.Tv
        n.contains("desktop") || n.contains("كمبيوتر") || n.contains("pc") -> Icons.Rounded.Computer
        n.contains("laptop") || n.contains("لاب") -> Icons.Rounded.Laptop
        else -> Icons.Rounded.Smartphone
    }
}

/** Big page title + muted subtitle, optional back / action round buttons. */
@Composable
fun PageHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actionIcon: ImageVector? = null,
    onActionClick: (() -> Unit)? = null
) {
    val pal = LocalPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(pal.card)
                ) {
                    // RTL: back points right, like the reference menus.
                    Icon(Icons.Rounded.ArrowForward, contentDescription = "رجوع", tint = pal.text)
                }
            }
            Column {
                Text(title, color = pal.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                if (subtitle != null) {
                    Text(subtitle, color = pal.muted, fontSize = 13.sp)
                }
            }
        }
        if (actionIcon != null && onActionClick != null) {
            IconButton(
                onClick = onActionClick,
                modifier = Modifier.size(42.dp).clip(CircleShape).background(pal.card)
            ) {
                Icon(actionIcon, contentDescription = null, tint = pal.primary)
            }
        }
    }
}

/** Kept name/signature from the neon theme; now the new header style. */
@Composable
fun ScreenHeader(
    title: String,
    subtitle: String,
    actionIcon: ImageVector? = null,
    onActionClick: (() -> Unit)? = null
) = PageHeader(title = title, subtitle = subtitle, actionIcon = actionIcon, onActionClick = onActionClick)

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalPalette.current
    val base = modifier.fillMaxWidth()
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = base,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, pal.border),
            colors = CardDefaults.cardColors(containerColor = pal.card),
            content = content
        )
    } else {
        Card(
            modifier = base,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, pal.border),
            colors = CardDefaults.cardColors(containerColor = pal.card),
            content = content
        )
    }
}

/** Colored rounded icon tile, like the reference menus. */
@Composable
fun IconTile(icon: ImageVector, color: Color, size: Int = 52) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(color, color.copy(alpha = 0.82f))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size((size * 0.52f).dp))
    }
}

@Composable
fun SectionTitle(text: String) {
    val pal = LocalPalette.current
    Text(text, color = pal.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
}

/** Menu row: icon tile + title/subtitle + chevron (reference style). */
@Composable
fun MenuRow(
    icon: ImageVector,
    color: Color,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val pal = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconTile(icon, color, size = 46)
        Column(Modifier.weight(1f)) {
            Text(title, color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(subtitle, color = pal.muted, fontSize = 12.sp)
            }
        }
        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = pal.muted)
    }
}

@Composable
fun PrimaryButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val pal = LocalPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = pal.primary,
            contentColor = pal.onPrimary,
            disabledContainerColor = pal.elevated,
            disabledContentColor = pal.muted
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/** Router status card (Home + Rules), restyled to the reference look. */
@Composable
fun RouterHeroCard(
    routerModel: String,
    routerIp: String,
    blockedCount: Int,
    totalCount: Int,
    connected: Boolean = true,
    deviceCount: Int? = null,
    onRefreshClick: () -> Unit
) {
    val pal = LocalPalette.current
    AppCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconTile(Icons.Rounded.Router, pal.blue, size = 56)
                    Column {
                        Text(routerModel, color = pal.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(routerIp, color = pal.muted, fontSize = 13.sp)
                    }
                }
                IconButton(
                    onClick = onRefreshClick,
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(pal.elevated)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "تحديث", tint = pal.primary)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    Modifier.weight(1f),
                    if (connected) "متصل بالراوتر" else "مش متصل — دوس تحديث",
                    if (connected) pal.green else pal.red
                )
                StatusPill(
                    Modifier.weight(1f),
                    "محظور: $blockedCount من $totalCount",
                    if (blockedCount > 0) pal.red else pal.primary
                )
                if (deviceCount != null) {
                    StatusPill(Modifier.weight(1f), "الأجهزة: $deviceCount", pal.blue)
                }
            }
        }
    }
}

@Composable
fun StatusPill(modifier: Modifier = Modifier, label: String, dotColor: Color) {
    val pal = LocalPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(pal.elevated)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
        Text(label, color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

/** Bedtime / block-all banner (functionality unchanged since v1.11.0). */
@Composable
fun SleepModeBanner(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.horizontalGradient(listOf(Color(0xFFC62828), Color(0xFFFF4081)))
            )
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                Column {
                    Text("اقفل الكل (وضع النوم)", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("حظر فوري لجميع الأجهزة المسجلة", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                }
            }
            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = Color.White)
        }
    }
}

/** Kept name/signature; now the teal primary button of the new look. */
@Composable
fun NeonGradientButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    PrimaryButton(text = text, icon = icon, onClick = onClick)
}

@Composable
fun ModernTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false
) {
    val pal = LocalPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = pal.primary,
            unfocusedBorderColor = pal.border,
            focusedLabelColor = pal.primary,
            unfocusedLabelColor = pal.muted,
            focusedTextColor = pal.text,
            unfocusedTextColor = pal.text,
            focusedContainerColor = pal.elevated,
            unfocusedContainerColor = pal.elevated
        )
    )
}

/**
 * Floating pill bottom nav (reference style): white/dark card bar floating
 * above the bottom edge, selected tab inside a tinted pill, device-count
 * badge on the devices tab.
 * Tabs: 0 الرئيسية, 1 القواعد, 2 الأجهزة, 3 الأدوات, 4 الإعدادات.
 */
@Composable
fun FloatingNav(selectedIndex: Int, deviceCount: Int, onSelect: (Int) -> Unit) {
    val pal = LocalPalette.current
    val items = listOf(
        Pair("الرئيسية", Icons.Rounded.Home),
        Pair("القواعد", Icons.Rounded.Shield),
        Pair("الأجهزة", Icons.Rounded.Devices),
        Pair("الأدوات", Icons.Rounded.Build),
        Pair("الإعدادات", Icons.Rounded.Settings)
    )
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .shadow(10.dp, RoundedCornerShape(30.dp))
            .clip(RoundedCornerShape(30.dp))
            .background(pal.card)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            items.forEachIndexed { index, (title, icon) ->
                val selected = selectedIndex == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (selected) pal.primaryContainer else Color.Transparent)
                        .clickable { onSelect(index) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BadgedBox(
                            badge = {
                                if (index == 2 && deviceCount > 0) {
                                    Badge(containerColor = pal.red, contentColor = Color.White) {
                                        Text("$deviceCount", fontSize = 10.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = if (selected) pal.primary else pal.muted,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = title,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) pal.primary else pal.muted
                        )
                    }
                }
            }
        }
    }
}
