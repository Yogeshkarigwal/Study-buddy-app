package com.strawbie.study.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.strawbie.study.data.db.YouTubeQueueItemEntity
import com.strawbie.study.ui.theme.LocalStrawbieColors

object YouTubeUrlParser {
    fun extractVideoId(url: String): String? {
        val regexes = listOf(
            Regex("""[?&]v=([a-zA-Z0-9_-]{11})"""),
            Regex("""youtu\.be/([a-zA-Z0-9_-]{11})"""),
            Regex("""youtube\.com/embed/([a-zA-Z0-9_-]{11})"""),
            Regex("""youtube\.com/shorts/([a-zA-Z0-9_-]{11})"""),
        )
        return regexes.firstNotNullOfOrNull { it.find(url)?.groupValues?.getOrNull(1) }
    }

    fun extractPlaylistId(url: String): String? {
        return Regex("""[?&]list=([a-zA-Z0-9_-]+)""").find(url)?.groupValues?.getOrNull(1)
    }

    fun embedUrl(videoId: String?, playlistId: String?): String? {
        return when {
            playlistId != null && videoId != null ->
                "https://www.youtube-nocookie.com/embed/$videoId?list=$playlistId&rel=0"
            playlistId != null ->
                "https://www.youtube-nocookie.com/embed/videoseries?list=$playlistId&rel=0"
            videoId != null ->
                "https://www.youtube-nocookie.com/embed/$videoId?rel=0"
            else -> null
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeEmbedDialog(
    item: YouTubeQueueItemEntity,
    onDismiss: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    val context = LocalContext.current
    val embed = YouTubeUrlParser.embedUrl(item.videoId, item.playlistId)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = c.surfaceGlassStrong,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(8.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = c.textPrimary)
                    }
                }

                if (embed != null) {
                    val html = """
                        <!DOCTYPE html>
                        <html>
                        <body style="margin:0;padding:0;background:#000;">
                          <iframe width="100%" height="100%"
                            src="$embed"
                            frameborder="0"
                            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                            allowfullscreen></iframe>
                        </body>
                        </html>
                    """.trimIndent()

                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                webChromeClient = WebChromeClient()
                                webViewClient = WebViewClient()
                                loadDataWithBaseURL("https://www.youtube-nocookie.com", html, "text/html", "UTF-8", null)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }

                Text(
                    text = "Uses YouTube's official privacy-enhanced player. For guaranteed ad-free focus music, use your local MP3 library, bundled offline tracks, or YouTube Premium.",
                    fontSize = 11.sp,
                    color = c.textSecondary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
                        }
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = c.accent)
                        Text("  Open in YouTube", color = c.accent)
                    }
                }
            }
        }
    }
}
