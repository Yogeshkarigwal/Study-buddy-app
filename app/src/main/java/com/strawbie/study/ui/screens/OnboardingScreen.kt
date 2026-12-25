package com.strawbie.study.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.strawbie.study.R
import com.strawbie.study.ui.components.GlassCard
import com.strawbie.study.ui.components.RoomBackdrop
import com.strawbie.study.ui.theme.LocalStrawbieColors
import com.strawbie.study.ui.theme.StrawberryBlush

private val supportedLanguages = listOf(
    "English",
    "हिन्दी",
    "Hinglish",
    "日本語",
    "한국어",
    "Español",
    "Français",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onComplete: (name: String, language: String, ageConfirmed: Boolean) -> Unit,
) {
    val c = LocalStrawbieColors.current
    val context = LocalContext.current

    var name by remember { mutableStateOf("") }
    var selectedLanguage by remember { mutableStateOf("English") }
    var ageConfirmed by remember { mutableStateOf(false) }
    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
    }

    Box(modifier = Modifier.fillMaxSize()) {
        RoomBackdrop(
            isChillMode = false,
            roomTheme = "GOLDEN",
            selectedSceneId = "BRICK_DAWN",
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            GlassCard(
                strong = true,
                shape = RoundedCornerShape(30.dp),
                contentPadding = PaddingValues(22.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Image(
                        painter = painterResource(R.drawable.strawbie_avatar),
                        contentDescription = "Studio avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Welcome to Your Study Lab",
                        style = MaterialTheme.typography.headlineSmall,
                        color = c.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Your private focus workspace & lo-fi studio.\nWorks 100% offline — no account needed.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = "What should Strawbie call you?",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textPrimary,
                        modifier = Modifier.align(Alignment.Start),
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 24) name = it },
                        placeholder = { Text("Your name (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StrawberryBlush,
                            unfocusedBorderColor = c.borderGlass,
                            focusedContainerColor = Color.White.copy(alpha = 0.65f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.45f),
                            focusedTextColor = c.textPrimary,
                            unfocusedTextColor = c.textPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Language",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textPrimary,
                        modifier = Modifier.align(Alignment.Start),
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        supportedLanguages.forEach { lang ->
                            val selected = lang == selectedLanguage
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) StrawberryBlush else Color.White.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) StrawberryBlush else c.borderGlass,
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedLanguage = lang },
                            ) {
                                Text(
                                    text = lang,
                                    color = if (selected) Color.White else c.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                        OutlinedButton(
                            onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, StrawberryBlush.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Allow Timer & Reminder Alerts",
                                color = c.textPrimary,
                                fontSize = 13.sp,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    } else if (notifGranted) {
                        Text(
                            text = "✓ Notifications ready for live focus timer",
                            color = Color(0xFF4C865E),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    // 13+ age gate
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { ageConfirmed = !ageConfirmed }
                            .padding(vertical = 4.dp),
                    ) {
                        Checkbox(
                            checked = ageConfirmed,
                            onCheckedChange = { ageConfirmed = it },
                            colors = CheckboxDefaults.colors(checkedColor = StrawberryBlush),
                        )
                        Text(
                            text = "I am 13 or older. I understand Strawbie is an AI study character, not a real person.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onComplete(name, selectedLanguage, ageConfirmed) },
                        enabled = ageConfirmed,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StrawberryBlush,
                            contentColor = Color.White,
                            disabledContainerColor = StrawberryBlush.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text(
                            text = "Enter Strawbie's Room 🍓",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
