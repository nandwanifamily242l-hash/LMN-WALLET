package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AreaPhoto
import kotlinx.coroutines.launch

sealed interface CarouselActiveMedia {
    data class Photo(val index: Int, val total: Int) : CarouselActiveMedia
    data class Video(val index: Int, val url: String, val total: Int) : CarouselActiveMedia
    data object AddMedia : CarouselActiveMedia
}

@Composable
fun MultiMediaSwipeCarousel(
    images: List<String>,
    videoUrl: String = "",
    videoUrls: List<String> = emptyList(),
    onImagesChanged: (List<String>) -> Unit,
    onVideoUrlChanged: (String) -> Unit = {},
    onVideoUrlsChanged: (List<String>) -> Unit = {},
    onActiveMediaChanged: (CarouselActiveMedia) -> Unit = {},
    modifier: Modifier = Modifier,
    heightDp: Int = 270,
    fillAvailableHeight: Boolean = false,
    isEditable: Boolean = true
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Consolidate video URLs (up to 20 links supported)
    val effectiveVideoUrls = remember(videoUrls, videoUrl) {
        val list = mutableListOf<String>()
        if (videoUrls.isNotEmpty()) {
            list.addAll(videoUrls.filter { it.isNotBlank() })
        }
        if (list.isEmpty() && videoUrl.isNotBlank()) {
            list.add(videoUrl.trim())
        }
        list.distinct().take(20)
    }

    var selectedVideoIndex by remember { mutableStateOf(0) }
    var isAddingNewLink by remember { mutableStateOf(false) }
    var newLinkInput by remember { mutableStateOf("") }

    // Screen size mode for in-place video playback (0 = Standard 380dp, 1 = Large 480dp [Default], 2 = Theater 560dp)
    var videoScreenSizeMode by remember { mutableStateOf(1) }
    val targetVideoHeightDp = when (videoScreenSizeMode) {
        0 -> 380
        1 -> 480
        else -> 560
    }

    // Synchronize video change callback
    val updateVideosList: (List<String>) -> Unit = { updatedList ->
        val trimmed = updatedList.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(20)
        onVideoUrlsChanged(trimmed)
        onVideoUrlChanged(trimmed.firstOrNull() ?: "")
    }

    // Active image being edited in ImageEditorDialog
    var editingPhotoIndex by remember { mutableStateOf<Int?>(null) }

    // Launcher for picking additional photos (up to 10 photos)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            coroutineScope.launch {
                val newBase64List = uris.mapNotNull { uri ->
                    ImageUtils.uriToBase64(context, uri)
                }.filter { it.isNotBlank() }
                if (newBase64List.isNotEmpty()) {
                    val combined = (images + newBase64List).distinct().take(10)
                    onImagesChanged(combined)
                }
            }
        }
    }

    // Carousel structure:
    // Pages 0 until images.size: Photos
    // Carousel structure:
    // Pages 0 until photoPagesCount: Photos (Images first)
    // Pages photoPagesCount until photoPagesCount + videoPagesCount: Videos & Reels (One page per link, in last!)
    // Page photoPagesCount + videoPagesCount: Add Media page (if editable)
    val photoPagesCount = images.size
    val videoPagesCount = effectiveVideoUrls.size
    val addMediaPageIndex = if (isEditable) photoPagesCount + videoPagesCount else -1
    val totalPagesCount = photoPagesCount + videoPagesCount + (if (isEditable) 1 else 0)

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { totalPagesCount.coerceAtLeast(1) }
    )

    // Keep pager within valid bounds when individual photos/links are deleted
    val safeTotalPages = totalPagesCount.coerceAtLeast(1)
    LaunchedEffect(safeTotalPages) {
        if (pagerState.currentPage >= safeTotalPages) {
            pagerState.scrollToPage((safeTotalPages - 1).coerceAtLeast(0))
        }
    }

    // Report which specific photo or video link the user is currently viewing
    LaunchedEffect(pagerState.currentPage, photoPagesCount, effectiveVideoUrls, isEditable) {
        val page = pagerState.currentPage
        val active: CarouselActiveMedia = when {
            page < photoPagesCount -> CarouselActiveMedia.Photo(index = page, total = photoPagesCount)
            page < photoPagesCount + videoPagesCount -> {
                val videoIdx = page - photoPagesCount
                CarouselActiveMedia.Video(
                    index = videoIdx,
                    url = effectiveVideoUrls[videoIdx],
                    total = videoPagesCount
                )
            }
            else -> CarouselActiveMedia.AddMedia
        }
        onActiveMediaChanged(active)
    }

    val isVideoPage = pagerState.currentPage in photoPagesCount until (photoPagesCount + videoPagesCount)
    val currentTargetHeightDp = if (isVideoPage) targetVideoHeightDp else heightDp
    val animatedCarouselHeight by animateDpAsState(
        targetValue = currentTargetHeightDp.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "carousel_height_anim"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Carousel Container (Smoothly animates to enlarged size when swiped to video)
        val boxModifier = if (fillAvailableHeight && !isVideoPage) {
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0F172A))
        } else {
            Modifier
                .fillMaxWidth()
                .height(animatedCarouselHeight)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0F172A))
        }
        Box(
            modifier = boxModifier,
            contentAlignment = Alignment.Center
        ) {
            HorizontalPager(
                state = pagerState,
                key = { page ->
                    when {
                        page < photoPagesCount -> "photo_${page}_${images[page].hashCode()}"
                        page < photoPagesCount + videoPagesCount -> "video_${effectiveVideoUrls[page - photoPagesCount]}"
                        else -> "add_media"
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("multi_media_horizontal_pager")
            ) { page ->
                when {
                    // 1. Photo Pages
                    page < photoPagesCount -> {
                        val currentBase64 = images[page]
                        val bitmap: Bitmap? = remember(currentBase64) {
                            ImageUtils.base64ToBitmap(currentBase64)
                        }

                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Photo ${page + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    tint = Color.Gray,
                                    modifier = Modifier.size(48.dp)
                                )
                            }

                            // Top-Left Page Badge
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.70f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Collections,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Photo ${page + 1} of $photoPagesCount",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Top-Right: Delete This Photo Only (when editable and more than 1 photo exists)
                            if (isEditable && images.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            val updated = images.toMutableList()
                                            if (page in updated.indices) {
                                                updated.removeAt(page)
                                                onImagesChanged(updated)
                                            }
                                        }
                                        .testTag("delete_carousel_photo_$page"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color(0xFFD32F2F).copy(alpha = 0.90f),
                                        shadowElevation = 2.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete photo ${page + 1}",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Delete",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Bottom Controls: Crop & Edit + Right Swipe Hint
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Right swipe hint
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Black.copy(alpha = 0.60f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Swipe 👉 for video & more",
                                            color = Color.LightGray,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                // Crop & Edit button
                                if (isEditable) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.Black.copy(alpha = 0.75f),
                                        modifier = Modifier
                                            .clickable { editingPhotoIndex = page }
                                            .testTag("carousel_crop_button_$page")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Crop,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Crop & Edit",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Individual Video / Reel Pages (Images first, Videos/Reels in last, swipe one by one!)
                    page in photoPagesCount until (photoPagesCount + videoPagesCount) -> {
                        val videoIdx = page - photoPagesCount
                        val currentUrl = effectiveVideoUrls[videoIdx]
                        val photoHelper = remember(currentUrl) { AreaPhoto(videoUrl = currentUrl) }
                        val platformLabel = photoHelper.getVideoPlatformName(currentUrl)
                        val isYouTube = photoHelper.isYouTube(currentUrl)
                        val isInstagram = photoHelper.isInstagram(currentUrl)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF0B132B))
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Top header bar for the active video/reel
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Left: Video/Reel counter badge
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = when {
                                            isInstagram -> Color(0xFFC13584)
                                            isYouTube -> Color(0xFFE50914)
                                            else -> Color(0xFF1E293B)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isInstagram) "Reel ${videoIdx + 1} of $videoPagesCount" else "Video ${videoIdx + 1} of $videoPagesCount",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "($platformLabel)",
                                                color = Color.White.copy(alpha = 0.85f),
                                                fontSize = 10.sp
                                            )
                                        }
                                    }

                                    // Right controls: In-place screen size mode toggle + Delete link button
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF1E293B),
                                            modifier = Modifier
                                                .clickable {
                                                    videoScreenSizeMode = (videoScreenSizeMode + 1) % 3
                                                }
                                                .testTag("toggle_video_screen_size_pill")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ZoomOutMap,
                                                    contentDescription = null,
                                                    tint = Color(0xFF38BDF8),
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = when (videoScreenSizeMode) {
                                                        0 -> "Std"
                                                        1 -> "Large"
                                                        else -> "Theater"
                                                    },
                                                    color = Color(0xFF38BDF8),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        if (isEditable) {
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable {
                                                        val updated = effectiveVideoUrls.toMutableList()
                                                        if (videoIdx in updated.indices) {
                                                            updated.removeAt(videoIdx)
                                                            updateVideosList(updated)
                                                        }
                                                    }
                                                    .testTag("delete_carousel_video_$videoIdx"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = Color(0xFFD32F2F).copy(alpha = 0.90f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = "Delete link ${videoIdx + 1}",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            text = "Delete",
                                                            color = Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Embedded video player for this specific link
                                key(currentUrl) {
                                    EmbeddedVideoPlayer(
                                        videoUrl = currentUrl,
                                        heightDp = (animatedCarouselHeight.value.toInt() - 48).coerceAtLeast(360),
                                        showExternalButton = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Bottom swipe hint
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (videoIdx > 0) "👈 Previous link" else "👈 Photos",
                                        color = Color.Gray,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = if (videoIdx < videoPagesCount - 1) "Swipe 👉 for link ${videoIdx + 2}" else if (isEditable) "Swipe 👉 to add media" else "End of media",
                                        color = Color.LightGray,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // 3. Add Media Page (Options to upload another photo or embed another video/reel link)
                    page == addMediaPageIndex -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF0F172A))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Add Media to This Note",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )

                                // Option 1: Upload Photo
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                        .testTag("carousel_add_photo_card")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AddPhotoAlternate,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Upload Another Photo",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Attach up to 10 photos (${images.size}/10 added)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.LightGray
                                            )
                                        }
                                    }
                                }

                                // Option 2: Embed Video / Reel Link
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .background(Color(0xFFE50914).copy(alpha = 0.2f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color(0xFFE50914),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = "Embed Video / Reel Link",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "YouTube or Instagram Reel (${effectiveVideoUrls.size}/20 added)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.LightGray
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        OutlinedTextField(
                                            value = newLinkInput,
                                            onValueChange = { newLinkInput = it },
                                            placeholder = { Text("Paste YouTube or Reel URL...", color = Color.Gray, fontSize = 12.sp) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("carousel_video_link_input"),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = Color(0xFF38BDF8),
                                                unfocusedBorderColor = Color.Gray
                                            )
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFFB71C1C),
                                                    modifier = Modifier.clickable {
                                                        newLinkInput = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
                                                    }
                                                ) {
                                                    Text(
                                                        text = "+ YouTube Demo",
                                                        color = Color.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFF4A148C),
                                                    modifier = Modifier.clickable {
                                                        newLinkInput = "https://www.instagram.com/reel/C3b4Z0s/"
                                                    }
                                                ) {
                                                    Text(
                                                        text = "+ Reel Demo",
                                                        color = Color.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }

                                            Button(
                                                onClick = {
                                                    if (newLinkInput.isNotBlank()) {
                                                        val updated = (effectiveVideoUrls + newLinkInput.trim()).distinct().take(20)
                                                        updateVideosList(updated)
                                                        newLinkInput = ""
                                                        coroutineScope.launch {
                                                            pagerState.animateScrollToPage(photoPagesCount + updated.size - 1)
                                                        }
                                                    }
                                                },
                                                enabled = newLinkInput.isNotBlank(),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("carousel_attach_video_btn")
                                            ) {
                                                Text("Attach", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Left Chevron navigation arrow
            if (pagerState.currentPage > 0) {
                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                        .size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Previous page",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Right Chevron navigation arrow
            if (pagerState.currentPage < totalPagesCount - 1) {
                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                        .size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Next page",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Navigation Indicator Bar (Pills for each photo + video + upload)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Photo page indicators (Images first)
            for (i in 0 until photoPagesCount) {
                val isSelected = pagerState.currentPage == i
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = 3.dp, vertical = 2.dp)
                        .clickable {
                            coroutineScope.launch { pagerState.animateScrollToPage(i) }
                        }
                        .testTag("photo_indicator_pill_$i")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Collections,
                            contentDescription = null,
                            tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Photo ${i + 1}",
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 2. Video & Reel page indicators (Videos/Reels in last, one by one!)
            for (v in 0 until videoPagesCount) {
                val pageIdx = photoPagesCount + v
                val isSelected = pagerState.currentPage == pageIdx
                val url = effectiveVideoUrls[v]
                val isInstagram = remember(url) { AreaPhoto(videoUrl = url).isInstagram(url) }
                val label = if (isInstagram) "📸 Reel ${v + 1}" else "▶ Video ${v + 1}"

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        isSelected -> if (isInstagram) Color(0xFFC13584) else Color(0xFFE50914)
                        isInstagram -> Color(0xFFC13584).copy(alpha = 0.25f)
                        else -> Color(0xFFE50914).copy(alpha = 0.25f)
                    },
                    modifier = Modifier
                        .padding(horizontal = 3.dp, vertical = 2.dp)
                        .clickable {
                            coroutineScope.launch { pagerState.animateScrollToPage(pageIdx) }
                        }
                        .testTag("video_indicator_pill_$v")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = if (isSelected) Color.White else if (isInstagram) Color(0xFFC13584) else Color(0xFFE50914),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else if (isInstagram) Color(0xFFC13584) else Color(0xFFE50914)
                        )
                    }
                }
            }

            // 3. Add Media shortcut pill
            if (isEditable) {
                val isAddSelected = pagerState.currentPage == addMediaPageIndex
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isAddSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = 3.dp, vertical = 2.dp)
                        .clickable {
                            coroutineScope.launch { pagerState.animateScrollToPage(addMediaPageIndex) }
                        }
                        .testTag("add_media_indicator_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = if (isAddSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "+ Add Media",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isAddSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Modal ImageEditorDialog for cropping the selected photo in the carousel
    editingPhotoIndex?.let { index ->
        val targetBase64 = images.getOrNull(index)
        if (targetBase64 != null && targetBase64.isNotBlank()) {
            ImageEditorDialog(
                initialBase64 = targetBase64,
                onDismiss = { editingPhotoIndex = null },
                onSaveImage = { editedBase64 ->
                    val updated = images.toMutableList()
                    if (index < updated.size) {
                        updated[index] = editedBase64
                        onImagesChanged(updated)
                    }
                    editingPhotoIndex = null
                }
            )
        }
    }
}
