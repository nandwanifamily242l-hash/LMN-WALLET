package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ZoomInMap
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AreaPhoto

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EmbeddedVideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier,
    heightDp: Int = 420, // Default enlarged height for clear in-place viewing
    showExternalButton: Boolean = true
) {
    val context = LocalContext.current
    val photoHelper = remember(videoUrl) { AreaPhoto(videoUrl = videoUrl) }
    val isYouTube = photoHelper.isYouTube()
    val isInstagram = photoHelper.isInstagram()
    val ytVideoId = photoHelper.getYouTubeVideoId()
    val instaEmbedUrl = photoHelper.getInstagramEmbedUrl()

    var isFullScreenOpen by remember { mutableStateOf(false) }
    var isPlayerEnlarged by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val effectiveHeight = if (isPlayerEnlarged) (heightDp + 120).coerceAtLeast(520) else heightDp
    val animatedHeight by animateDpAsState(
        targetValue = effectiveHeight.dp,
        label = "embedded_video_player_height"
    )

    DisposableEffect(videoUrl) {
        onDispose {
            webViewRef?.apply {
                loadUrl("about:blank")
                stopLoading()
                onPause()
                destroy()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0F172A))
    ) {
        // Platform header bar with In-Place Enlarge & Fullscreen buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when {
                        isYouTube -> Color(0xFFE50914)
                        isInstagram -> Color(0xFFC13584)
                        else -> MaterialTheme.colorScheme.primary
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isYouTube -> Icons.Default.PlayArrow
                                else -> Icons.Default.Videocam
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                isYouTube -> "YouTube"
                                isInstagram -> "Instagram Reel"
                                else -> "Video"
                            },
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = videoUrl,
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // In-Place Enlarge View Toggle Button (Watch bigger right in the screen)
                IconButton(
                    onClick = { isPlayerEnlarged = !isPlayerEnlarged },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("toggle_enlarge_video_button")
                ) {
                    Icon(
                        imageVector = if (isPlayerEnlarged) Icons.Default.ZoomInMap else Icons.Default.ZoomOutMap,
                        contentDescription = if (isPlayerEnlarged) "Fit Size" else "Enlarge Player Screen",
                        tint = if (isPlayerEnlarged) Color(0xFF38BDF8) else Color.LightGray,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Full Screen Modal Button
                IconButton(
                    onClick = { isFullScreenOpen = true },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("open_fullscreen_video_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = "Full Screen Video",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (showExternalButton) {
                    IconButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(videoUrl))
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("open_external_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = "Open video externally",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Enlarged Embedded player container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedHeight)
                .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("embedded_video_webview"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            builtInZoomControls = false
                            displayZoomControls = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                        }
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                return false // stay inside WebView
                            }
                        }
                        webViewRef = this
                    }
                },
                update = { webView ->
                    webViewRef = webView
                    if (isYouTube && ytVideoId != null) {
                        val htmlContent = """
                            <!DOCTYPE html>
                            <html>
                            <head>
                              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
                              <style>
                                * { margin: 0; padding: 0; box-sizing: border-box; }
                                html, body { width: 100%; height: 100%; background: #000; overflow: hidden; display: flex; align-items: center; justify-content: center; }
                                iframe { width: 100vw; height: 100vh; min-height: 280px; border: none; }
                              </style>
                            </head>
                            <body>
                              <iframe 
                                src="https://www.youtube-nocookie.com/embed/$ytVideoId?playsinline=1&rel=0&modestbranding=1&enablejsapi=1" 
                                title="YouTube video player" 
                                frameborder="0" 
                                allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share; fullscreen" 
                                allowfullscreen>
                              </iframe>
                            </body>
                            </html>
                        """.trimIndent()
                        webView.loadDataWithBaseURL("https://www.youtube.com", htmlContent, "text/html", "UTF-8", null)
                    } else if (isInstagram && instaEmbedUrl != null) {
                        // Instagram reels with full height in enlarged container
                        val instaHtml = """
                            <!DOCTYPE html>
                            <html>
                            <head>
                              <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=yes">
                              <style>
                                * { margin: 0; padding: 0; box-sizing: border-box; }
                                html, body { width: 100%; height: 100%; background: #000; overflow-y: auto; -webkit-overflow-scrolling: touch; display: flex; justify-content: center; align-items: flex-start; }
                                .container { width: 100%; max-width: 520px; height: 100%; min-height: 100%; display: flex; justify-content: center; }
                                iframe { width: 100%; height: 100%; min-height: 440px; border: none; }
                              </style>
                            </head>
                            <body>
                              <div class="container">
                                <iframe src="$instaEmbedUrl" allowtransparency="true" frameborder="0" scrolling="yes" allowfullscreen></iframe>
                              </div>
                            </body>
                            </html>
                        """.trimIndent()
                        webView.loadDataWithBaseURL("https://www.instagram.com", instaHtml, "text/html", "UTF-8", null)
                    } else {
                        webView.loadUrl(videoUrl)
                    }
                }
            )

            // Floating "Enlarge Screen" / "Full Screen" bottom-end controls
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // In-place Enlarge Screen Chip
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.75f),
                    modifier = Modifier
                        .clickable { isPlayerEnlarged = !isPlayerEnlarged }
                        .testTag("floating_enlarge_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isPlayerEnlarged) Icons.Default.ZoomInMap else Icons.Default.ZoomOutMap,
                            contentDescription = "Enlarge Screen",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isPlayerEnlarged) "Fit View" else "Enlarge Screen",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Full Screen Chip
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.75f),
                    modifier = Modifier
                        .clickable { isFullScreenOpen = true }
                        .testTag("floating_fullscreen_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "Full Screen",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Full Screen",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Dedicated Fullscreen Video Dialog
    if (isFullScreenOpen) {
        FullScreenVideoDialog(
            videoUrl = videoUrl,
            onDismiss = { isFullScreenOpen = false }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FullScreenVideoDialog(
    videoUrl: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val photoHelper = remember(videoUrl) { AreaPhoto(videoUrl = videoUrl) }
    val isYouTube = photoHelper.isYouTube()
    val isInstagram = photoHelper.isInstagram()
    val ytVideoId = photoHelper.getYouTubeVideoId()
    val instaEmbedUrl = photoHelper.getInstagramEmbedUrl()

    var fullScreenWebView by remember { mutableStateOf<WebView?>(null) }
    var customViewContainer by remember { mutableStateOf<FrameLayout?>(null) }
    var activeCustomView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    DisposableEffect(videoUrl) {
        onDispose {
            fullScreenWebView?.apply {
                loadUrl("about:blank")
                stopLoading()
                onPause()
                destroy()
            }
        }
    }

    Dialog(
        onDismissRequest = {
            if (activeCustomView != null) {
                customViewCallback?.onCustomViewHidden()
                activeCustomView = null
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Full Screen Header Bar
                Surface(
                    color = Color(0xFF0F172A),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color.White.copy(alpha = 0.15f), CircleShape)
                                    .testTag("fullscreen_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Full Screen",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = when {
                                        isYouTube -> "YouTube Player (Full Screen)"
                                        isInstagram -> "Instagram Reel (Full View)"
                                        else -> "Video Player"
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = videoUrl,
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(videoUrl))
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color.White.copy(alpha = 0.15f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = "Open externally",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Full Screen WebView Body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color.Black)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val rootLayout = FrameLayout(ctx)
                            customViewContainer = rootLayout

                            val webView = WebView(ctx).apply {
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    mediaPlaybackRequiresUserGesture = false
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    setSupportZoom(true)
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                        activeCustomView = view
                                        customViewCallback = callback
                                        if (view != null) {
                                            rootLayout.addView(view, FrameLayout.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT
                                            ))
                                        }
                                    }

                                    override fun onHideCustomView() {
                                        if (activeCustomView != null) {
                                            rootLayout.removeView(activeCustomView)
                                            activeCustomView = null
                                            customViewCallback?.onCustomViewHidden()
                                        }
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                        return false
                                    }
                                }
                            }
                            fullScreenWebView = webView
                            rootLayout.addView(webView)
                            rootLayout
                        },
                        update = { _ ->
                            val webView = fullScreenWebView ?: return@AndroidView
                            if (isYouTube && ytVideoId != null) {
                                val html = """
                                    <!DOCTYPE html>
                                    <html>
                                    <head>
                                      <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
                                      <style>
                                        * { margin: 0; padding: 0; box-sizing: border-box; }
                                        html, body { width: 100%; height: 100%; background: #000; overflow: hidden; display: flex; align-items: center; justify-content: center; }
                                        iframe { width: 100vw; height: 100vh; border: none; }
                                      </style>
                                    </head>
                                    <body>
                                      <iframe 
                                        src="https://www.youtube-nocookie.com/embed/$ytVideoId?autoplay=1&playsinline=1&rel=0&modestbranding=1&enablejsapi=1" 
                                        title="YouTube video player" 
                                        frameborder="0" 
                                        allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share; fullscreen" 
                                        allowfullscreen>
                                      </iframe>
                                    </body>
                                    </html>
                                """.trimIndent()
                                webView.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
                            } else if (isInstagram && instaEmbedUrl != null) {
                                val html = """
                                    <!DOCTYPE html>
                                    <html>
                                    <head>
                                      <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=yes">
                                      <style>
                                        * { margin: 0; padding: 0; box-sizing: border-box; }
                                        html, body { width: 100%; height: 100%; background: #000; overflow-y: auto; -webkit-overflow-scrolling: touch; }
                                        .center-box { width: 100%; min-height: 100%; display: flex; justify-content: center; align-items: center; padding: 8px 0; }
                                        iframe { width: 100%; max-width: 540px; height: 95vh; min-height: 600px; border: none; }
                                      </style>
                                    </head>
                                    <body>
                                      <div class="center-box">
                                        <iframe src="$instaEmbedUrl" allowtransparency="true" frameborder="0" scrolling="yes" allowfullscreen></iframe>
                                      </div>
                                    </body>
                                    </html>
                                """.trimIndent()
                                webView.loadDataWithBaseURL("https://www.instagram.com", html, "text/html", "UTF-8", null)
                            } else {
                                webView.loadUrl(videoUrl)
                            }
                        }
                    )
                }
            }
        }
    }
}
