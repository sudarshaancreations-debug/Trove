package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.ElectricLemon
import com.example.ui.theme.HeatherPurple
import com.example.ui.theme.LocalTroveColors
import com.example.ui.theme.RoyalAmethyst
import com.example.ui.theme.WarmSand
import java.text.SimpleDateFormat
import java.util.Locale

// 5 permanent primary navigation destinations
enum class TroveTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    SPENDING("Spending", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_spending"),
    ADD("Add", Icons.Filled.Add, Icons.Filled.Add, "nav_add"),
    COLLECTIONS("Collections", Icons.Filled.Folder, Icons.Outlined.Folder, "nav_collections"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
fun TroveBottomBar(
    selectedTab: TroveTab,
    onSelectTab: (TroveTab) -> Unit
) {
    val tc = LocalTroveColors.current
    Surface(
        color = tc.surface,
        tonalElevation = 0.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, tc.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TroveTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                if (tab == TroveTab.ADD) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .testTag(tab.testTag)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(6.dp, CircleShape, ambientColor = tc.accentPrimary, spotColor = tc.accentPrimary)
                                .clip(CircleShape)
                                .background(if (isSelected) tc.inkPrimary else tc.accentPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add and analyze content with AI",
                                tint = if (isSelected) tc.canvas else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) tc.accentPrimary else tc.inkMuted,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .testTag(tab.testTag)
                            .size(width = 64.dp, height = 54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (isSelected) tc.accentPrimary else tc.inkMuted,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) tc.accentPrimary else tc.inkMuted,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TroveNavigationRail(
    selectedTab: TroveTab,
    onSelectTab: (TroveTab) -> Unit
) {
    val tc = LocalTroveColors.current
    Surface(
        color = tc.surface,
        border = BorderStroke(1.dp, tc.border),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxHeight()
            .width(88.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 20.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Saveyo",
                tint = tc.accentPrimary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(8.dp))
            TroveTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                if (tab == TroveTab.ADD) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) tc.inkPrimary else tc.accentPrimary)
                            .clickable { onSelectTab(tab) }
                            .testTag(tab.testTag)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add and analyze content with AI",
                            tint = if (isSelected) tc.canvas else MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) tc.accentSoft else Color.Transparent)
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 10.dp)
                            .testTag(tab.testTag)
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (isSelected) tc.accentPrimary else tc.inkMuted,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) tc.accentPrimary else tc.inkMuted,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PorcelainCard(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    cornerRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tc = LocalTroveColors.current
    val resolvedContainer = if (containerColor == Color.Unspecified) tc.surface else containerColor
    val cardModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(onClick = onClick)
    } else {
        modifier
    }
    Surface(
        color = resolvedContainer,
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(1.dp, tc.border),
        shadowElevation = if (tc.isDark) 0.dp else 2.dp,
        modifier = cardModifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun ElectricLemonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = Icons.Filled.AutoAwesome,
    enabled: Boolean = true
) {
    val tc = LocalTroveColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = tc.lemon,
            contentColor = tc.lemonInk,
            disabledContainerColor = tc.border.copy(alpha = 0.6f),
            disabledContentColor = tc.inkMuted
        ),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun EditorialSegmentedPill(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTroveColors.current
    Surface(
        color = tc.surface,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, tc.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, title ->
                val selected = idx == selectedIndex
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) tc.accentPrimary else Color.Transparent)
                        .clickable { onSelect(idx) }
                        .testTag("segment_${title.lowercase().replace(" ", "_")}")
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else tc.inkMuted,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VerificationBadge(verified: Boolean, modifier: Modifier = Modifier) {
    val tc = LocalTroveColors.current
    StatusPill(
        text = if (verified) "Verified" else "AI Estimate",
        backgroundColor = if (verified) tc.successSoft else tc.warningSoft,
        contentColor = if (verified) tc.success else tc.warning,
        modifier = modifier
    )
}

data class DonutSlice(
    val label: String,
    val amount: Double,
    val color: Color
)

@Composable
fun SpendingDonutChart(
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier
) {
    val tc = LocalTroveColors.current
    val total = slices.sumOf { it.amount }.coerceAtLeast(1.0)
    val effectiveSlices = if (slices.isEmpty() || slices.sumOf { it.amount } <= 0.0) {
        listOf(
            DonutSlice("Essentials", 1.0, tc.border),
            DonutSlice("Available", 1.0, tc.accentSoft)
        )
    } else slices

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(188.dp)
    ) {
        Canvas(modifier = Modifier.size(188.dp)) {
            val strokeWidth = 34.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            var startAngle = -90f
            effectiveSlices.forEach { slice ->
                val sweep = ((slice.amount / total) * 360.0).toFloat().coerceAtLeast(3f)
                drawArc(
                    color = slice.color,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                startAngle += sweep
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(tc.surface)
                .border(1.dp, tc.border, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Outlined.ShoppingBag,
                contentDescription = "Spending summary chart",
                tint = tc.inkPrimary,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

val ChartPalette = listOf(
    RoyalAmethyst,
    HeatherPurple,
    ElectricLemon,
    WarmSand,
    DeepPlum,
    Color(0xFFC5A3E6)
)

// --- ZERO-PERMISSION ANDROID INTENTS (Google Maps, System Calendar, Data Export) ---

fun openGoogleMapsSearch(context: Context, query: String) {
    if (query.isBlank()) return
    val encoded = Uri.encode(query.trim())
    val mapUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")
    val intent = Intent(Intent.ACTION_VIEW, mapUri)
    runCatching { context.startActivity(intent) }
}

fun openGoogleMapsDirections(context: Context, destination: String) {
    if (destination.isBlank()) return
    val encoded = Uri.encode(destination.trim())
    val dirUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$encoded")
    val intent = Intent(Intent.ACTION_VIEW, dirUri)
    runCatching { context.startActivity(intent) }
}

fun openExternalUrl(context: Context, url: String) {
    if (url.isBlank()) return
    val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
    runCatching { context.startActivity(intent) }
}

fun openExternalCalendarInsert(
    context: Context,
    title: String,
    dateIso: String,
    location: String,
    notes: String
) {
    val startMillis = runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso)?.time
    }.getOrNull() ?: System.currentTimeMillis()

    val intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, title)
        putExtra(CalendarContract.Events.EVENT_LOCATION, location)
        putExtra(CalendarContract.Events.DESCRIPTION, notes)
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis + 10 * 3600_000L)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 12 * 3600_000L)
    }
    runCatching { context.startActivity(intent) }
}

fun shareTextExport(context: Context, title: String, content: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, content)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, title)) }
}
