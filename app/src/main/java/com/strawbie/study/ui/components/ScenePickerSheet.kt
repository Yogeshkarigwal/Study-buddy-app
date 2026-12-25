package com.strawbie.study.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strawbie.study.data.model.LabScene
import com.strawbie.study.data.model.LabScenes
import com.strawbie.study.ui.theme.LocalStrawbieColors
import com.strawbie.study.ui.theme.StrawberryBlush

@Composable
fun SceneThumbnailStrip(
    selectedSceneId: String,
    onSelectScene: (LabScene) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalStrawbieColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LabScenes.all.forEach { scene ->
            val selected = scene.id == selectedSceneId
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) StrawberryBlush else c.borderGlass,
                ),
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(9f / 14f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectScene(scene) },
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(scene.drawableRes),
                        contentDescription = scene.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.45f to Color.Transparent,
                                    1f to Color(0xCC12141E),
                                )
                            )
                    )
                    if (selected) {
                        Surface(
                            shape = CircleShape,
                            color = StrawberryBlush,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(20.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Active",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = scene.title,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 12.sp,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(7.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SceneGallerySheetContent(
    selectedSceneId: String,
    autoSceneByMode: Boolean,
    onSelectScene: (LabScene) -> Unit,
    onNextScene: () -> Unit,
    onToggleAutoMode: (Boolean) -> Unit,
) {
    val c = LocalStrawbieColors.current
    val active = LabScenes.byId(selectedSceneId)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Switch Studio Art",
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.textPrimary,
                )
                Text(
                    text = "Active: ${active.title} (${LabScenes.all.size} scenes)",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                )
            }
            Button(
                onClick = onNextScene,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = StrawberryBlush),
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Next", fontSize = 12.sp)
            }
        }

        SceneThumbnailStrip(
            selectedSceneId = selectedSceneId,
            onSelectScene = onSelectScene,
        )

        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Auto-match Study / Chill lighting",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textPrimary,
                )
                Text(
                    text = "Uses Brick Loft Dawn in Study Mode and Midnight Lab in Chill Mode",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                )
            }
            Switch(
                checked = autoSceneByMode,
                onCheckedChange = onToggleAutoMode,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = StrawberryBlush,
                    checkedThumbColor = Color.White,
                ),
            )
        }
    }
}
