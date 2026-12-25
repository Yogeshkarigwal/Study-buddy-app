package com.strawbie.study.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strawbie.study.data.prefs.UserPrefs
import com.strawbie.study.service.InstalledAppInfo
import com.strawbie.study.service.LocketPermissionHelper
import com.strawbie.study.ui.theme.LocalStrawbieColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LocketSheetContent(
    userPrefs: UserPrefs,
    onSetEnabled: (Boolean) -> Unit,
    onSetMode: (String) -> Unit,
    onToggleBlockedPackage: (String) -> Unit,
    onClose: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }

    val accessibilityOk = LocketPermissionHelper.isAccessibilityEnabled(context)
    val usageOk = LocketPermissionHelper.isUsageStatsGranted(context)
    val overlayOk = LocketPermissionHelper.isOverlayGranted(context)

    LaunchedEffect(Unit) {
        installedApps = withContext(Dispatchers.IO) {
            LocketPermissionHelper.getLaunchableApps(context)
        }
    }

    val filtered = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) installedApps
        else installedApps.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Locket App Blocker", style = MaterialTheme.typography.headlineSmall, color = c.textPrimary)
                Text(
                    "Early unlock costs 1 ◈ Spark · ${userPrefs.locketBlockedPackages.size} apps selected",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = c.textPrimary)
            }
        }

        // Master Toggle
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = c.chipFill,
            border = BorderStroke(1.dp, c.borderGlass),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Locket Shield", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                    Text(
                        if (userPrefs.locketEnabled) "Active and guarding selected apps" else "Paused — distractions allowed",
                        fontSize = 11.sp,
                        color = c.textSecondary,
                    )
                }
                Switch(
                    checked = userPrefs.locketEnabled,
                    onCheckedChange = onSetEnabled,
                    colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = Color.White),
                )
            }
        }

        // Mode picker: Focus Block vs Indefinite
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "FOCUS_BLOCK" to "Focus Block (Unlocks on Break)",
                "INDEFINITE" to "Indefinite Lock",
            ).forEach { (key, label) ->
                val selected = userPrefs.locketMode == key
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) c.accent else c.chipFill,
                    border = BorderStroke(1.dp, if (selected) c.accent else c.borderGlass),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSetMode(key) },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else c.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // Permission Setup Row
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = c.accentMuted,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Required Android Setup (One-Time)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
                LocketPermRow("Accessibility Service (detects app open)", accessibilityOk) {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
                LocketPermRow("Usage Access (optional fallback)", usageOk) {
                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                }
                LocketPermRow("Appear on Top (One UI reliability)", overlayOk) {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                    )
                }
            }
        }

        // Search apps
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search installed apps...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 140.dp, max = 260.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(filtered, key = { it.packageName }) { appInfo ->
                val checked = appInfo.packageName in userPrefs.locketBlockedPackages
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleBlockedPackage(appInfo.packageName) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleBlockedPackage(appInfo.packageName) },
                        colors = CheckboxDefaults.colors(checkedColor = c.accent),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(appInfo.label, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                        Text(appInfo.packageName, fontSize = 10.sp, color = c.textSecondary)
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun LocketPermRow(label: String, granted: Boolean, onOpen: () -> Unit) {
    val c = LocalStrawbieColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = (if (granted) "✓ " else "• ") + label,
            fontSize = 11.sp,
            color = if (granted) c.secondary else c.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (!granted) {
            Button(
                onClick = onOpen,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text("Enable", fontSize = 10.sp)
            }
        }
    }
}
