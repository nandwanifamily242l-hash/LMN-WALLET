package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class CropAspectRatio(val label: String, val ratio: Float?) {
    FREE("Manual / Free", null),
    SQUARE("1:1 Square", 1.0f),
    STANDARD("4:3 Standard", 4f / 3f),
    PORTRAIT("3:4 Portrait", 3f / 4f),
    WIDESCREEN("16:9 Widescreen", 16f / 9f)
}

enum class EditorToolTab {
    CROP, ZOOM, ROTATE, FILTERS
}

private enum class CropHandle {
    NONE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT,
    EDGE_TOP, EDGE_BOTTOM, EDGE_LEFT, EDGE_RIGHT, CENTER
}

@Composable
fun ImageEditorDialog(
    initialBase64: String,
    onDismiss: () -> Unit,
    onSaveImage: (newBase64: String) -> Unit
) {
    val initialBitmap = remember(initialBase64) {
        ImageUtils.base64ToBitmap(initialBase64)
    }

    if (initialBitmap == null) {
        onDismiss()
        return
    }

    var currentWorkingBitmap by remember { mutableStateOf(initialBitmap) }
    var scale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    // Normalized Manual Crop Rect (0.0f to 1.0f relative to image bounds)
    var cropLeftFrac by remember { mutableFloatStateOf(0.05f) }
    var cropTopFrac by remember { mutableFloatStateOf(0.05f) }
    var cropRightFrac by remember { mutableFloatStateOf(0.95f) }
    var cropBottomFrac by remember { mutableFloatStateOf(0.95f) }

    var selectedCropRatio by remember { mutableStateOf(CropAspectRatio.FREE) }
    var activeFilter by remember { mutableStateOf(ImageUtils.ImageFilterType.ORIGINAL) }
    var activeTab by remember { mutableStateOf(EditorToolTab.CROP) }

    val density = LocalDensity.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF121212)),
            color = Color(0xFF121212)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Top Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_image_editor_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Manual Crop & Edit",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Drag corners or edges to crop freely",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF38BDF8)
                        )
                    }

                    Button(
                        onClick = {
                            val finalFiltered = ImageUtils.applyFilter(currentWorkingBitmap, activeFilter)
                            val base64 = ImageUtils.bitmapToBase64(finalFiltered, quality = 80, maxBase64Chars = 350_000)
                            onSaveImage(base64)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("save_edited_image_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Canvas / Image Preview Area with Interactive Draggable Manual Crop Box
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF18181B))
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    val containerW = maxWidth.value * density.density
                    val containerH = maxHeight.value * density.density

                    val displayBitmap = remember(currentWorkingBitmap, activeFilter) {
                        ImageUtils.applyFilter(currentWorkingBitmap, activeFilter)
                    }

                    val bmpW = displayBitmap.width.toFloat()
                    val bmpH = displayBitmap.height.toFloat()

                    // Compute fit layout bounds inside container
                    val fitScale = if (bmpW > 0 && bmpH > 0) {
                        minOf(containerW / bmpW, containerH / bmpH)
                    } else 1f

                    val dispW = bmpW * fitScale
                    val dispH = bmpH * fitScale
                    val dispLeft = (containerW - dispW) / 2f
                    val dispTop = (containerH - dispH) / 2f

                    // Pixel coordinates of crop rectangle
                    val cropLeftPx = dispLeft + cropLeftFrac * dispW
                    val cropTopPx = dispTop + cropTopFrac * dispH
                    val cropRightPx = dispLeft + cropRightFrac * dispW
                    val cropBottomPx = dispTop + cropBottomFrac * dispH

                    val touchRadius = with(density) { 38.dp.toPx() }
                    var activeHandle by remember { mutableStateOf(CropHandle.NONE) }

                    // Image Display Layer
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(activeTab) {
                                if (activeTab == EditorToolTab.ZOOM) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        scale = (scale * zoom).coerceIn(1f, 5f)
                                        val maxPan = (scale - 1f) * 400f
                                        panX = (panX + pan.x).coerceIn(-maxPan, maxPan)
                                        panY = (panY + pan.y).coerceIn(-maxPan, maxPan)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Image(
                            bitmap = displayBitmap.asImageBitmap(),
                            contentDescription = "Editing Preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = panX,
                                    translationY = panY
                                )
                        )
                    }

                    // Interactive Draggable Crop Overlay (Handles manual dragging with NO fixed ratio)
                    if (activeTab == EditorToolTab.CROP) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(dispW, dispH, dispLeft, dispTop, cropLeftPx, cropTopPx, cropRightPx, cropBottomPx) {
                                    detectDragGestures(
                                        onDragStart = { pos ->
                                            val x = pos.x
                                            val y = pos.y

                                            // Check 4 corners first
                                            activeHandle = when {
                                                hypot(x - cropLeftPx, y - cropTopPx) <= touchRadius -> CropHandle.TOP_LEFT
                                                hypot(x - cropRightPx, y - cropTopPx) <= touchRadius -> CropHandle.TOP_RIGHT
                                                hypot(x - cropLeftPx, y - cropBottomPx) <= touchRadius -> CropHandle.BOTTOM_LEFT
                                                hypot(x - cropRightPx, y - cropBottomPx) <= touchRadius -> CropHandle.BOTTOM_RIGHT
                                                // Check 4 edges
                                                x in (cropLeftPx - touchRadius)..(cropRightPx + touchRadius) && abs(y - cropTopPx) <= touchRadius -> CropHandle.EDGE_TOP
                                                x in (cropLeftPx - touchRadius)..(cropRightPx + touchRadius) && abs(y - cropBottomPx) <= touchRadius -> CropHandle.EDGE_BOTTOM
                                                y in (cropTopPx - touchRadius)..(cropBottomPx + touchRadius) && abs(x - cropLeftPx) <= touchRadius -> CropHandle.EDGE_LEFT
                                                y in (cropTopPx - touchRadius)..(cropBottomPx + touchRadius) && abs(x - cropRightPx) <= touchRadius -> CropHandle.EDGE_RIGHT
                                                // Check center area to move the whole crop box
                                                x in cropLeftPx..cropRightPx && y in cropTopPx..cropBottomPx -> CropHandle.CENTER
                                                else -> CropHandle.NONE
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            if (dispW <= 0 || dispH <= 0 || activeHandle == CropHandle.NONE) return@detectDragGestures

                                            val dx = dragAmount.x / dispW
                                            val dy = dragAmount.y / dispH
                                            val minBox = 0.08f

                                            when (activeHandle) {
                                                CropHandle.TOP_LEFT -> {
                                                    cropLeftFrac = (cropLeftFrac + dx).coerceIn(0f, cropRightFrac - minBox)
                                                    cropTopFrac = (cropTopFrac + dy).coerceIn(0f, cropBottomFrac - minBox)
                                                }
                                                CropHandle.TOP_RIGHT -> {
                                                    cropRightFrac = (cropRightFrac + dx).coerceIn(cropLeftFrac + minBox, 1f)
                                                    cropTopFrac = (cropTopFrac + dy).coerceIn(0f, cropBottomFrac - minBox)
                                                }
                                                CropHandle.BOTTOM_LEFT -> {
                                                    cropLeftFrac = (cropLeftFrac + dx).coerceIn(0f, cropRightFrac - minBox)
                                                    cropBottomFrac = (cropBottomFrac + dy).coerceIn(cropTopFrac + minBox, 1f)
                                                }
                                                CropHandle.BOTTOM_RIGHT -> {
                                                    cropRightFrac = (cropRightFrac + dx).coerceIn(cropLeftFrac + minBox, 1f)
                                                    cropBottomFrac = (cropBottomFrac + dy).coerceIn(cropTopFrac + minBox, 1f)
                                                }
                                                CropHandle.EDGE_TOP -> {
                                                    cropTopFrac = (cropTopFrac + dy).coerceIn(0f, cropBottomFrac - minBox)
                                                }
                                                CropHandle.EDGE_BOTTOM -> {
                                                    cropBottomFrac = (cropBottomFrac + dy).coerceIn(cropTopFrac + minBox, 1f)
                                                }
                                                CropHandle.EDGE_LEFT -> {
                                                    cropLeftFrac = (cropLeftFrac + dx).coerceIn(0f, cropRightFrac - minBox)
                                                }
                                                CropHandle.EDGE_RIGHT -> {
                                                    cropRightFrac = (cropRightFrac + dx).coerceIn(cropLeftFrac + minBox, 1f)
                                                }
                                                CropHandle.CENTER -> {
                                                    val w = cropRightFrac - cropLeftFrac
                                                    val h = cropBottomFrac - cropTopFrac
                                                    val newLeft = (cropLeftFrac + dx).coerceIn(0f, 1f - w)
                                                    val newTop = (cropTopFrac + dy).coerceIn(0f, 1f - h)
                                                    cropLeftFrac = newLeft
                                                    cropRightFrac = newLeft + w
                                                    cropTopFrac = newTop
                                                    cropBottomFrac = newTop + h
                                                }
                                                CropHandle.NONE -> {}
                                            }
                                        },
                                        onDragEnd = { activeHandle = CropHandle.NONE },
                                        onDragCancel = { activeHandle = CropHandle.NONE }
                                    )
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cW = size.width
                                val cH = size.height

                                val cl = cropLeftPx.coerceIn(0f, cW)
                                val ct = cropTopPx.coerceIn(0f, cH)
                                val cr = cropRightPx.coerceIn(cl, cW)
                                val cb = cropBottomPx.coerceIn(ct, cH)
                                val boxW = cr - cl
                                val boxH = cb - ct

                                val scrimColor = Color.Black.copy(alpha = 0.65f)

                                // 1. Dark semi-transparent scrim around crop box
                                drawRect(scrimColor, topLeft = Offset(0f, 0f), size = Size(cW, ct)) // Top
                                drawRect(scrimColor, topLeft = Offset(0f, cb), size = Size(cW, cH - cb)) // Bottom
                                drawRect(scrimColor, topLeft = Offset(0f, ct), size = Size(cl, boxH)) // Left
                                drawRect(scrimColor, topLeft = Offset(cr, ct), size = Size(cW - cr, boxH)) // Right

                                // 2. Crop rectangle boundary border
                                drawRect(
                                    color = Color.White.copy(alpha = 0.85f),
                                    topLeft = Offset(cl, ct),
                                    size = Size(boxW, boxH),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )

                                // 3. Rule of Thirds Grid lines
                                val thirdW = boxW / 3f
                                val thirdH = boxH / 3f
                                val gridColor = Color.White.copy(alpha = 0.35f)
                                val gridStroke = 1.dp.toPx()

                                drawLine(gridColor, Offset(cl + thirdW, ct), Offset(cl + thirdW, cb), strokeWidth = gridStroke)
                                drawLine(gridColor, Offset(cl + thirdW * 2f, ct), Offset(cl + thirdW * 2f, cb), strokeWidth = gridStroke)
                                drawLine(gridColor, Offset(cl, ct + thirdH), Offset(cr, ct + thirdH), strokeWidth = gridStroke)
                                drawLine(gridColor, Offset(cl, ct + thirdH * 2f), Offset(cr, ct + thirdH * 2f), strokeWidth = gridStroke)

                                // 4. Corner L-Brackets (Matching standard Android photo editor UI)
                                val bracketLen = 22.dp.toPx()
                                val bracketThick = 4.dp.toPx()
                                val cornerColor = Color.White

                                // Top-Left
                                drawLine(cornerColor, Offset(cl - 1f, ct), Offset(cl + bracketLen, ct), strokeWidth = bracketThick)
                                drawLine(cornerColor, Offset(cl, ct - 1f), Offset(cl, ct + bracketLen), strokeWidth = bracketThick)

                                // Top-Right
                                drawLine(cornerColor, Offset(cr - bracketLen, ct), Offset(cr + 1f, ct), strokeWidth = bracketThick)
                                drawLine(cornerColor, Offset(cr, ct - 1f), Offset(cr, ct + bracketLen), strokeWidth = bracketThick)

                                // Bottom-Left
                                drawLine(cornerColor, Offset(cl - 1f, cb), Offset(cl + bracketLen, cb), strokeWidth = bracketThick)
                                drawLine(cornerColor, Offset(cl, cb - bracketLen), Offset(cl, cb + 1f), strokeWidth = bracketThick)

                                // Bottom-Right
                                drawLine(cornerColor, Offset(cr - bracketLen, cb), Offset(cr + 1f, cb), strokeWidth = bracketThick)
                                drawLine(cornerColor, Offset(cr, cb - bracketLen), Offset(cr, cb + 1f), strokeWidth = bracketThick)

                                // 5. Edge Drag Bar Handles
                                val edgeBarLen = 18.dp.toPx()
                                val edgeThick = 3.dp.toPx()

                                // Top Edge Bar
                                drawLine(cornerColor, Offset(cl + boxW / 2f - edgeBarLen / 2f, ct), Offset(cl + boxW / 2f + edgeBarLen / 2f, ct), strokeWidth = edgeThick)
                                // Bottom Edge Bar
                                drawLine(cornerColor, Offset(cl + boxW / 2f - edgeBarLen / 2f, cb), Offset(cl + boxW / 2f + edgeBarLen / 2f, cb), strokeWidth = edgeThick)
                                // Left Edge Bar
                                drawLine(cornerColor, Offset(cl, ct + boxH / 2f - edgeBarLen / 2f), Offset(cl, ct + boxH / 2f + edgeBarLen / 2f), strokeWidth = edgeThick)
                                // Right Edge Bar
                                drawLine(cornerColor, Offset(cr, ct + boxH / 2f - edgeBarLen / 2f), Offset(cr, ct + boxH / 2f + edgeBarLen / 2f), strokeWidth = edgeThick)
                            }
                        }
                    }

                    // Live Resolution & Status Badge
                    val croppedPixelW = ((cropRightFrac - cropLeftFrac) * currentWorkingBitmap.width).roundToInt().coerceAtLeast(1)
                    val croppedPixelH = ((cropBottomFrac - cropTopFrac) * currentWorkingBitmap.height).roundToInt().coerceAtLeast(1)

                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.75f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Crop,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Manual Crop: $croppedPixelW × $croppedPixelH px (${selectedCropRatio.label})",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Tool Navigation Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTab == EditorToolTab.CROP,
                        onClick = { activeTab = EditorToolTab.CROP },
                        label = { Text("Manual Crop") },
                        leadingIcon = { Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = activeTab == EditorToolTab.ROTATE,
                        onClick = { activeTab = EditorToolTab.ROTATE },
                        label = { Text("Rotate & Flip") },
                        leadingIcon = { Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = activeTab == EditorToolTab.ZOOM,
                        onClick = { activeTab = EditorToolTab.ZOOM },
                        label = { Text("Zoom & Pan") },
                        leadingIcon = { Icon(Icons.Default.ZoomIn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = activeTab == EditorToolTab.FILTERS,
                        onClick = { activeTab = EditorToolTab.FILTERS },
                        label = { Text("Filters") },
                        leadingIcon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Tool Configuration Panel
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF1E1E1E),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        when (activeTab) {
                            EditorToolTab.CROP -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Crop Mode (Drag handles freely):",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    TextButton(
                                        onClick = {
                                            cropLeftFrac = 0.02f
                                            cropTopFrac = 0.02f
                                            cropRightFrac = 0.98f
                                            cropBottomFrac = 0.98f
                                            selectedCropRatio = CropAspectRatio.FREE
                                        },
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text("Select All", fontSize = 11.sp, color = Color(0xFF38BDF8))
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CropAspectRatio.entries.forEach { ratio ->
                                        val isSelected = selectedCropRatio == ratio
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                selectedCropRatio = ratio
                                                if (ratio.ratio != null) {
                                                    // Adjust crop box to ratio while preserving center
                                                    val curCenterX = (cropLeftFrac + cropRightFrac) / 2f
                                                    val curCenterY = (cropTopFrac + cropBottomFrac) / 2f
                                                    val aspect = ratio.ratio
                                                    val targetW: Float
                                                    val targetH: Float
                                                    if (aspect >= 1f) {
                                                        targetW = 0.85f
                                                        targetH = (targetW / aspect).coerceAtMost(0.85f)
                                                    } else {
                                                        targetH = 0.85f
                                                        targetW = (targetH * aspect).coerceAtMost(0.85f)
                                                    }
                                                    cropLeftFrac = (curCenterX - targetW / 2f).coerceIn(0f, 1f - targetW)
                                                    cropRightFrac = cropLeftFrac + targetW
                                                    cropTopFrac = (curCenterY - targetH / 2f).coerceIn(0f, 1f - targetH)
                                                    cropBottomFrac = cropTopFrac + targetH
                                                }
                                            },
                                            label = { Text(ratio.label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = if (ratio == CropAspectRatio.FREE) Color(0xFF0284C7) else MaterialTheme.colorScheme.secondary,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = {
                                        // Execute precise manual crop on bitmap based on draggable box
                                        val srcW = currentWorkingBitmap.width
                                        val srcH = currentWorkingBitmap.height
                                        val startX = (cropLeftFrac * srcW).roundToInt().coerceIn(0, srcW - 1)
                                        val startY = (cropTopFrac * srcH).roundToInt().coerceIn(0, srcH - 1)
                                        val targetW = ((cropRightFrac - cropLeftFrac) * srcW).roundToInt().coerceIn(10, srcW - startX)
                                        val targetH = ((cropBottomFrac - cropTopFrac) * srcH).roundToInt().coerceIn(10, srcH - startY)

                                        currentWorkingBitmap = Bitmap.createBitmap(
                                            currentWorkingBitmap,
                                            startX,
                                            startY,
                                            targetW,
                                            targetH
                                        )
                                        // Reset crop box for next operation
                                        cropLeftFrac = 0.05f
                                        cropTopFrac = 0.05f
                                        cropRightFrac = 0.95f
                                        cropBottomFrac = 0.95f
                                        scale = 1f
                                        panX = 0f
                                        panY = 0f
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("apply_crop_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
                                ) {
                                    Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Apply Manual Crop", fontWeight = FontWeight.Bold)
                                }
                            }

                            EditorToolTab.ROTATE -> {
                                Text(
                                    text = "Rotation & Orientation",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            currentWorkingBitmap = ImageUtils.rotateBitmap(currentWorkingBitmap, 90f)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Rotate 90°")
                                    }

                                    Button(
                                        onClick = {
                                            currentWorkingBitmap = ImageUtils.flipBitmap(currentWorkingBitmap, horizontal = true, vertical = false)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                    ) {
                                        Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Flip H")
                                    }

                                    Button(
                                        onClick = {
                                            currentWorkingBitmap = ImageUtils.flipBitmap(currentWorkingBitmap, horizontal = false, vertical = true)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                    ) {
                                        Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Flip V")
                                    }
                                }
                            }

                            EditorToolTab.ZOOM -> {
                                Text(
                                    text = "Zoom: ${(scale * 100).toInt()}% (Pinch image or use slider)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { scale = (scale - 0.25f).coerceAtLeast(1f) }
                                    ) {
                                        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = Color.White)
                                    }

                                    Slider(
                                        value = scale,
                                        onValueChange = {
                                            scale = it
                                            if (it == 1f) {
                                                panX = 0f
                                                panY = 0f
                                            }
                                        },
                                        valueRange = 1f..4f,
                                        modifier = Modifier.weight(1f)
                                    )

                                    IconButton(
                                        onClick = { scale = (scale + 0.25f).coerceAtMost(4f) }
                                    ) {
                                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = Color.White)
                                    }
                                }
                            }

                            EditorToolTab.FILTERS -> {
                                Text(
                                    text = "Enhance & Adjust Color",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ImageUtils.ImageFilterType.entries.forEach { filter ->
                                        FilterChip(
                                            selected = activeFilter == filter,
                                            onClick = { activeFilter = filter },
                                            label = { Text(filter.label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Bottom Reset All button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            currentWorkingBitmap = initialBitmap
                            scale = 1f
                            panX = 0f
                            panY = 0f
                            cropLeftFrac = 0.05f
                            cropTopFrac = 0.05f
                            cropRightFrac = 0.95f
                            cropBottomFrac = 0.95f
                            selectedCropRatio = CropAspectRatio.FREE
                            activeFilter = ImageUtils.ImageFilterType.ORIGINAL
                        }
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Revert to Original", color = Color.LightGray)
                    }
                }
            }
        }
    }
}
