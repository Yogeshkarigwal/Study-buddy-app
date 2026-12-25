package com.strawbie.study.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strawbie.study.R
import com.strawbie.study.ui.components.GlassCard
import com.strawbie.study.ui.components.RoomBackdrop
import com.strawbie.study.ui.theme.LocalStrawbieColors

@Composable
fun LoginScreen(
    authError: String?,
    onClearError: () -> Unit,
    onSignInEmail: (email: String, password: String) -> Unit,
    onSignUpEmail: (name: String, email: String, password: String) -> Unit,
    onContinueGuest: (name: String) -> Unit,
) {
    val c = LocalStrawbieColors.current
    var isSignUp by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showGoogleNote by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        RoomBackdrop(
            isChillMode = false,
            roomTheme = "GOLDEN",
            selectedSceneId = "BRICK_DAWN",
            liveAnimationEnabled = true,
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
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(22.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Image(
                        painter = painterResource(R.drawable.strawbie_avatar),
                        contentDescription = "Focus Lab avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Focus Lab",
                        style = MaterialTheme.typography.headlineSmall,
                        color = c.textPrimary,
                    )
                    Text(
                        text = "Sign in to keep your personal workspace, tasks & study log separate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))

                    // Toggle: Create Account | Sign In
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(true to "Sign Up", false to "Sign In").forEach { (signup, label) ->
                            val active = isSignUp == signup
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) c.accent else c.chipFill,
                                border = BorderStroke(1.dp, if (active) c.accent else c.borderGlass),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        isSignUp = signup
                                        onClearError()
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        text = label,
                                        color = if (active) Color.White else c.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    if (isSignUp) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Your name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            onClearError()
                        },
                        label = { Text("Email") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            onClearError()
                        },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (authError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = authError,
                            color = Color(0xFFD94A38),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            if (isSignUp) onSignUpEmail(name, email, password)
                            else onSignInEmail(email, password)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.accent,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(
                            text = if (isSignUp) "Create Account & Enter" else "Sign In",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showGoogleNote = !showGoogleNote },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, c.borderGlass),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Firebase Cloud Status", color = c.textPrimary, fontSize = 13.sp)
                    }

                    if (showGoogleNote) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.accentMuted,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Connected to Firebase project brilliant-deployment-v3zd3 (DB: focus-lab-db, asia-south1). Sign Up / Sign In with Email above syncs your tasks, sessions & profile to Firestore with owner-only security rules. You can also export a CSV Spreadsheet for Google Sheets anytime.",
                                fontSize = 11.sp,
                                color = c.textPrimary,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { onContinueGuest(name) }) {
                        Text("Continue offline as Guest", color = c.textSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
