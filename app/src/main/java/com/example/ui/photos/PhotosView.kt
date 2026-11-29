package com.example.ui.photos

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material.icons.filled.Yard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.SuggestionChip
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AreaPhoto
import com.example.data.model.HouseArea
import com.example.ui.components.CarouselActiveMedia
import com.example.ui.components.CategoryManageItem
import com.example.ui.components.EditCategoryDialog
import com.example.ui.components.EmbeddedVideoPlayer
import com.example.ui.components.ImageEditorDialog
import com.example.ui.components.ImageUtils
import com.example.ui.components.ManageCategoriesDialog
import com.example.ui.components.MultiMediaSwipeCarousel
import com.example.ui.task.ManageAreasDialog
import com.example.viewmodel.TaskViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotosView(
    viewModel: TaskViewModel,
    allAreas: List<HouseArea>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val photosState by viewModel.photosState.collectAsState()
    val filteredPhotos by viewModel.filteredPhotos.collectAsState()
    val selectedArea by viewModel.selectedPhotoArea.collectAsState()
    val selectedCategory by viewModel.selectedPhotoCategory.collectAsState()
    val customCategories by viewModel.customCategories.collectAsState()
    val userCategoryPrefs by viewModel.userCategoryPrefsState.collectAsState()
    val recycleBinState by viewModel.recycleBinPhotos.collectAsState()

    val allCategoriesList = remember(customCategories, userCategoryPrefs, photosState) {
        val hiddenDefaults = userCategoryPrefs.hiddenPhotoDefaults
        val visibleDefaults = AreaPhoto.DEFAULT_CATEGORIES.filterNot { def ->
            hiddenDefaults.any { it.equals(def, ignoreCase = true) }
        }
        val photoCategories = (photosState as? UiState.Success)?.data?.map { it.category } ?: emptyList()
        (visibleDefaults + customCategories + photoCategories)
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    val isAllAreaSelected = selectedArea.isNullOrBlank() || selectedArea.equals("All", ignoreCase = true)
    val isAllCategorySelected = selectedCategory.isNullOrBlank() || selectedCategory.equals("All", ignoreCase = true)

    var activeDetailPhoto by remember { mutableStateOf<AreaPhoto?>(null) }
    var isAddPhotoDialogOpen by remember { mutableStateOf(false) }
    var isManageAreasOpen by remember { mutableStateOf(false) }
    var isManagePhotoCategoriesOpen by remember { mutableStateOf(false) }
    var editingPhotoCategoryItem by remember { mutableStateOf<CategoryManageItem?>(null) }
    var isAddAreaDialogOpen by remember { mutableStateOf(false) }
    var isAddCategoryDialogOpen by remember { mutableStateOf(false) }
    var isRecycleBinOpen by remember { mutableStateOf(false) }
    var pickedImageBase64 by remember { mutableStateOf("") }
    var isCompressingImage by remember { mutableStateOf(false) }
    var collapsedCategories by remember { mutableStateOf(setOf<String>()) }
    var pendingAddCategory by remember { mutableStateOf<String?>(null) }

    // Android Photo Picker launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCompressingImage = true
            coroutineScope.launch {
                val base64 = ImageUtils.uriToBase64(context, uri, maxDimension = 900)
                isCompressingImage = false
                if (base64.isNotBlank()) {
                    pickedImageBase64 = base64
                    isAddPhotoDialogOpen = true
                } else {
                    viewModel.reportMessage("Could not load selected image. Please try another photo.")
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. House Area Filter Chips with Edit Areas Pencil & Add Area chip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = isAllAreaSelected,
                    onClick = { viewModel.selectPhotoArea("All") },
                    label = { Text("All Areas") },
                    leadingIcon = if (isAllAreaSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    modifier = Modifier.testTag("photo_filter_all_areas")
                )

                // Pencil Button to Edit / Manage Areas directly in top scrollbar
                IconButton(
                    onClick = { isManageAreasOpen = true },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("btn_manage_areas_pencil")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit or Manage Areas",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                allAreas.forEach { area ->
                    val isSelected = selectedArea.equals(area.name, ignoreCase = true)
                    val areaColor = parseAreaColor(area.colorHex)
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectPhotoArea(area.name) },
                        label = { Text(area.name) },
                        leadingIcon = {
                            Icon(
                                imageVector = getAreaIcon(area.iconName),
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else areaColor,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = areaColor.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("photo_filter_${area.name.lowercase().replace(" ", "_")}")
                    )
                }

                // Add Area directly in top scrollbar
                FilterChip(
                    selected = false,
                    onClick = { isAddAreaDialogOpen = true },
                    label = { Text("+ Add Area", fontWeight = FontWeight.SemiBold) },
                    leadingIcon = {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("photo_filter_add_area")
                )
            }

            // 2. Category Filter Chips with Add Category directly in top scrollbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = isAllCategorySelected,
                    onClick = { viewModel.selectPhotoCategory("All") },
                    label = { Text("All Categories") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isAllCategorySelected) Icons.Default.Check else Icons.Default.Category,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    modifier = Modifier.testTag("photo_category_all")
                )

                IconButton(
                    onClick = { isManagePhotoCategoriesOpen = true },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("btn_manage_photo_categories_pencil")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit or Manage Photo Categories",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                allCategoriesList.forEach { cat ->
                    val isCatSelected = selectedCategory.equals(cat, ignoreCase = true)
                    FilterChip(
                        selected = isCatSelected,
                        onClick = { viewModel.selectPhotoCategory(cat) },
                        label = { Text(cat) },
                        leadingIcon = if (isCatSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        modifier = Modifier.testTag("photo_category_${cat.lowercase().replace(" ", "_").replace("&", "and")}")
                    )
                }

                // Add Category directly in top scrollbar
                FilterChip(
                    selected = false,
                    onClick = { isAddCategoryDialogOpen = true },
                    label = { Text("+ Add Category", fontWeight = FontWeight.SemiBold) },
                    leadingIcon = {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.testTag("photo_filter_add_category")
                )
            }

            // Stats & Add Photo Row + Recycle Bin
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val displayArea = if (isAllAreaSelected) "All Areas" else selectedArea
                val displayCategory = if (isAllCategorySelected) "" else " • $selectedCategory"
                Text(
                    text = "$displayArea$displayCategory (${filteredPhotos.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val groupedCategories = remember(filteredPhotos, allCategoriesList) {
                        val map = filteredPhotos.groupBy { it.category.ifBlank { "General" } }
                        val orderedKeys = (allCategoriesList.filter { cat ->
                            map.keys.any { it.equals(cat, ignoreCase = true) }
                        } + map.keys).distinctBy { it.lowercase() }
                        orderedKeys.mapNotNull { key ->
                            val photos = map.entries
                                .firstOrNull { it.key.equals(key, ignoreCase = true) }
                                ?.value ?: emptyList()
                            if (photos.isEmpty()) null else key to photos
                        }
                    }

                    if (groupedCategories.size > 1) {
                        val allCollapsed = groupedCategories.all { collapsedCategories.contains(it.first) }
                        IconButton(
                            onClick = {
                                collapsedCategories = if (allCollapsed) emptySet()
                                else groupedCategories.map { it.first }.toSet()
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("photos_toggle_collapse_all")
                        ) {
                            Icon(
                                imageVector = if (allCollapsed) Icons.Default.UnfoldMore else Icons.Default.UnfoldLess,
                                contentDescription = if (allCollapsed) "Expand all categories" else "Collapse all categories",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val recycleCount = (recycleBinState as? UiState.Success)?.data?.size ?: 0
                    FilledTonalButton(
                        onClick = { isRecycleBinOpen = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (recycleCount > 0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (recycleCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("top_recycle_bin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Recycle Bin",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (recycleCount > 0) "Recycle ($recycleCount)" else "Recycle",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    TextButton(
                        onClick = {
                            pendingAddCategory = null
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("top_add_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Photo")
                    }
                }
            }

            // Main Photos Content Grid organized by Collapsible Categories
            when (val state = photosState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(36.dp))
                    }
                }
                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                is UiState.Success -> {
                    if (filteredPhotos.isEmpty()) {
                        EmptyPhotosPlaceholder(
                            selectedArea = selectedArea,
                            selectedCategory = selectedCategory,
                            onPickPhoto = {
                                pendingAddCategory = null
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    } else {
                        val groupedCategories = remember(filteredPhotos, allCategoriesList) {
                            val map = filteredPhotos.groupBy { it.category.ifBlank { "General" } }
                            val orderedKeys = (allCategoriesList.filter { cat ->
                                map.keys.any { it.equals(cat, ignoreCase = true) }
                            } + map.keys).distinctBy { it.lowercase() }
                            orderedKeys.mapNotNull { key ->
                                val photos = map.entries
                                    .firstOrNull { it.key.equals(key, ignoreCase = true) }
                                    ?.value ?: emptyList()
                                if (photos.isEmpty()) null else key to photos
                            }
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("photos_grid")
                        ) {
                            groupedCategories.forEach { (categoryName, categoryPhotos) ->
                                val isCollapsed = collapsedCategories.contains(categoryName)

                                // Collapsible Category Header spanning full width
                                item(
                                    key = "photo_cat_header_$categoryName",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    PhotoCategorySectionHeader(
                                        categoryName = categoryName,
                                        count = categoryPhotos.size,
                                        isCollapsed = isCollapsed,
                                        onToggleCollapse = {
                                            collapsedCategories = if (isCollapsed) {
                                                collapsedCategories - categoryName
                                            } else {
                                                collapsedCategories + categoryName
                                            }
                                        },
                                        onEditCategory = {
                                            editingPhotoCategoryItem = CategoryManageItem(
                                                name = categoryName,
                                                itemCount = categoryPhotos.size,
                                                canDeleteWithItems = true
                                            )
                                        },
                                        onAddPhotoInCategory = {
                                            pendingAddCategory = categoryName
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    )
                                }

                                if (!isCollapsed) {
                                    items(categoryPhotos, key = { it.id }) { photo ->
                                        AreaPhotoCard(
                                            photo = photo,
                                            allAreas = allAreas,
                                            onClick = { activeDetailPhoto = photo },
                                            onOpenAi = { viewModel.openAiForPhoto(it) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Action Button to Add Area Photo
        FloatingActionButton(
            onClick = {
                pendingAddCategory = null
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("fab_add_photo"),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Add Area Photo")
        }

        // Processing / Compression Overlay
        if (isCompressingImage) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black.copy(alpha = 0.4f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text("Processing photo...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    // Manage Areas Dialog (pencil button in top scrollbar)
    if (isManageAreasOpen) {
        ManageAreasDialog(
            allAreas = allAreas,
            onDismiss = { isManageAreasOpen = false },
            onAddArea = { name, icon, color ->
                viewModel.addArea(name, icon, color)
                viewModel.selectPhotoArea(name)
            },
            onDeleteArea = { areaId ->
                viewModel.deleteArea(areaId)
            },
            onUpdateArea = { updated, oldName ->
                viewModel.updateArea(updated, oldName)
            }
        )
    }

    // Quick Add Area Dialog (top scrollbar "+ Add Area" chip)
    if (isAddAreaDialogOpen) {
        AddHouseAreaQuickDialog(
            onDismiss = { isAddAreaDialogOpen = false },
            onAddArea = { name, icon, color ->
                viewModel.addArea(name, icon, color)
                viewModel.selectPhotoArea(name)
                isAddAreaDialogOpen = false
            }
        )
    }

    // Quick Add Category Dialog (top scrollbar "+ Add Category" chip)
    if (isAddCategoryDialogOpen) {
        AddCategoryDialog(
            onDismiss = { isAddCategoryDialogOpen = false },
            onAddCategory = { newCategory ->
                viewModel.addCustomCategory(newCategory)
                viewModel.selectPhotoCategory(newCategory)
                isAddCategoryDialogOpen = false
            }
        )
    }

    // Manage Photo Categories Dialog (Add / Rename / Delete)
    if (isManagePhotoCategoriesOpen) {
        val allActivePhotos = (photosState as? UiState.Success)?.data ?: emptyList()
        val manageItems = remember(allCategoriesList, allActivePhotos) {
            allCategoriesList.map { cat ->
                val count = allActivePhotos.count { it.category.ifBlank { "General" }.equals(cat, ignoreCase = true) }
                CategoryManageItem(name = cat, itemCount = count, canDeleteWithItems = true)
            }
        }
        ManageCategoriesDialog(
            title = "Manage Photo Categories",
            categories = manageItems,
            destructiveDeleteLabel = "Move Photos to Recycle Bin",
            onDismiss = { isManagePhotoCategoriesOpen = false },
            onAddCategory = { newCategory ->
                viewModel.addCustomCategory(newCategory)
            },
            onRenameCategory = { oldName, newName ->
                if (collapsedCategories.any { it.equals(oldName, ignoreCase = true) }) {
                    collapsedCategories = collapsedCategories.filterNot { it.equals(oldName, ignoreCase = true) }.toSet() + newName
                }
                viewModel.renamePhotoCategory(oldName, newName)
            },
            onDeleteCategory = { catName, moveToBin ->
                collapsedCategories = collapsedCategories.filterNot { it.equals(catName, ignoreCase = true) }.toSet()
                viewModel.deletePhotoCategory(catName, moveToBin)
            }
        )
    }

    // Direct Edit Photo Category Dialog (when tapping pencil on section header)
    editingPhotoCategoryItem?.let { target ->
        EditCategoryDialog(
            category = target,
            existingCategories = allCategoriesList,
            destructiveDeleteLabel = "Move Photos to Recycle Bin",
            onDismiss = { editingPhotoCategoryItem = null },
            onRename = { oldName, newName ->
                editingPhotoCategoryItem = null
                if (collapsedCategories.any { it.equals(oldName, ignoreCase = true) }) {
                    collapsedCategories = collapsedCategories.filterNot { it.equals(oldName, ignoreCase = true) }.toSet() + newName
                }
                viewModel.renamePhotoCategory(oldName, newName)
            },
            onDelete = { catName, moveToBin ->
                editingPhotoCategoryItem = null
                collapsedCategories = collapsedCategories.filterNot { it.equals(catName, ignoreCase = true) }.toSet()
                viewModel.deletePhotoCategory(catName, moveToBin)
            }
        )
    }

    // Add Area Photo Dialog with Category & Notes options
    if (isAddPhotoDialogOpen && pickedImageBase64.isNotBlank()) {
        AddAreaPhotoDialog(
            initialArea = if (!selectedArea.isNullOrBlank() && !selectedArea.equals("All", ignoreCase = true)) {
                selectedArea ?: "Kitchen"
            } else {
                allAreas.firstOrNull()?.name ?: "Kitchen"
            },
            initialCategory = pendingAddCategory
                ?: if (!selectedCategory.isNullOrBlank() && !selectedCategory.equals("All", ignoreCase = true)) {
                    selectedCategory ?: "General"
                } else {
                    "General"
                },
            imageBase64 = pickedImageBase64,
            allAreas = allAreas,
            allCategories = allCategoriesList,
            onDismiss = {
                isAddPhotoDialogOpen = false
                pickedImageBase64 = ""
                pendingAddCategory = null
            },
            onSave = { area, caption, category, notes, videoUrl, imagesList, videoUrlsList ->
                viewModel.addPhoto(
                    area = area,
                    caption = caption,
                    category = category,
                    notes = notes,
                    videoUrl = videoUrl,
                    imagesBase64 = imagesList,
                    videoUrls = videoUrlsList
                )
                isAddPhotoDialogOpen = false
                pickedImageBase64 = ""
                pendingAddCategory = null
            },
            onAddArea = { name, icon, color ->
                viewModel.addArea(name, icon, color)
            },
            onAddCategory = { cat ->
                viewModel.addCustomCategory(cat)
            }
        )
    }

    // Photo Detail / Edit Dialog with full Notes, Category, and Lens/AI options
    activeDetailPhoto?.let { photo ->
        PhotoDetailDialog(
            photo = photo,
            allAreas = allAreas,
            allCategories = allCategoriesList,
            onDismiss = { activeDetailPhoto = null },
            onDelete = {
                viewModel.deletePhoto(photo.id)
                activeDetailPhoto = null
            },
            onUpdate = { updatedPhoto, message ->
                viewModel.updatePhoto(
                    photo = updatedPhoto,
                    successMessage = message ?: "Photo notes & details updated! 📝"
                )
                activeDetailPhoto = updatedPhoto
            },
            onOpenAi = { p ->
                viewModel.openAiForPhoto(p)
            },
            onAddArea = { name, icon, color ->
                viewModel.addArea(name, icon, color)
            },
            onAddCategory = { cat ->
                viewModel.addCustomCategory(cat)
            }
        )
    }

    // Recycle Bin Dialog
    if (isRecycleBinOpen) {
        val deletedPhotos = (recycleBinState as? UiState.Success)?.data ?: emptyList()
        RecycleBinDialog(
            deletedPhotos = deletedPhotos,
            allAreas = allAreas,
            onDismiss = { isRecycleBinOpen = false },
            onRestore = { photoId -> viewModel.restorePhoto(photoId) },
            onRestoreAll = { viewModel.restoreAllPhotos() },
            onPermanentDelete = { photoId -> viewModel.permanentDeletePhoto(photoId) },
            onEmptyBin = { viewModel.emptyRecycleBin() }
        )
    }
}

@Composable
private fun PhotoCategorySectionHeader(
    categoryName: String,
    count: Int,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onEditCategory: () -> Unit,
    onAddPhotoInCategory: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggleCollapse)
            .testTag("photo_category_header_${categoryName.lowercase().replace(" ", "_").replace("&", "and")}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isCollapsed) Icons.Default.KeyboardArrowRight else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isCollapsed) "Expand $categoryName" else "Collapse $categoryName",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Default.Category,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = categoryName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
            IconButton(
                onClick = onEditCategory,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("photo_edit_cat_${categoryName.lowercase().replace(" ", "_").replace("&", "and")}")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit or delete $categoryName category",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
            IconButton(
                onClick = onAddPhotoInCategory,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("photo_add_to_${categoryName.lowercase().replace(" ", "_").replace("&", "and")}")
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = "Add photo to $categoryName",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AreaPhotoCard(
    photo: AreaPhoto,
    allAreas: List<HouseArea>,
    onClick: () -> Unit,
    onOpenAi: (AreaPhoto) -> Unit = {}
) {
    val primaryImage = remember(photo) { photo.getPrimaryImage() }
    val bitmap: Bitmap? = remember(primaryImage) {
        ImageUtils.base64ToBitmap(primaryImage)
    }

    val areaConfig = allAreas.firstOrNull { it.name.equals(photo.area, ignoreCase = true) }
    val areaColor = parseAreaColor(areaConfig?.colorHex ?: "#0E736F")
    val allImagesCount = photo.getAllImages().size

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("photo_card_${photo.id}"),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = photo.caption.ifBlank { "${photo.area} photo" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Top-Left: Room / Area Pill Overlay
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = areaColor.copy(alpha = 0.90f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = getAreaIcon(areaConfig?.iconName ?: "home"),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = photo.area,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = Color.White
                        )
                    }
                }

                // Multi-Photo Count Badge (Stacked Photos)
                if (allImagesCount > 1) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.75f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 6.dp, top = 34.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Collections,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "$allImagesCount photos",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = Color.White
                            )
                        }
                    }
                }

                // Top-Right: AI Lens Action Pill (User requested option with every photo)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clickable { onOpenAi(photo) }
                        .testTag("photo_card_lens_button_${photo.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Lens",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "AI Lens",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Bottom-Left: Category Tag Pill
                val displayCategory = photo.category.ifBlank { "General" }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Category,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = displayCategory,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Bottom-End: Video Badge if embedded video exists
                if (photo.hasVideo()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            photo.isYouTube() -> Color(0xFFE50914)
                            photo.isInstagram() -> Color(0xFFC13584)
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when {
                                    photo.isYouTube() -> Icons.Default.PlayArrow
                                    else -> Icons.Default.Videocam
                                },
                                contentDescription = "Embedded video",
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            val vCount = photo.getAllVideoUrls().size
                            Text(
                                text = when {
                                    vCount > 1 -> "$vCount Videos"
                                    photo.isYouTube() -> "YouTube"
                                    photo.isInstagram() -> "Instagram"
                                    else -> "Video"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Content below photo
            Column(modifier = Modifier.padding(10.dp)) {
                if (photo.caption.isNotBlank()) {
                    Text(
                        text = photo.caption,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Video info indicator
                if (photo.hasVideo()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = when {
                                photo.isYouTube() -> Icons.Default.PlayArrow
                                else -> Icons.Default.Videocam
                            },
                            contentDescription = "Video attached",
                            tint = when {
                                photo.isYouTube() -> Color(0xFFE50914)
                                photo.isInstagram() -> Color(0xFFC13584)
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                photo.isYouTube() -> "YouTube video embedded"
                                photo.isInstagram() -> "Instagram reel embedded"
                                else -> "Embedded video link"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Notes Snippet preview
                if (photo.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Notes,
                            contentDescription = "Notes",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = photo.notes,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (photo.caption.isBlank()) {
                    Text(
                        text = "${photo.area} • ${photo.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Lens & AI Quick Search button trigger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.clickable { onOpenAi(photo) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "AI Search",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddAreaPhotoDialog(
    initialArea: String,
    initialCategory: String,
    imageBase64: String,
    allAreas: List<HouseArea>,
    allCategories: List<String> = AreaPhoto.DEFAULT_CATEGORIES,
    onDismiss: () -> Unit,
    onSave: (area: String, caption: String, category: String, notes: String, videoUrl: String, imagesList: List<String>, videoUrlsList: List<String>) -> Unit,
    onAddArea: (name: String, icon: String, color: String) -> Unit = { _, _, _ -> },
    onAddCategory: (category: String) -> Unit = {}
) {
    var selectedAreaName by remember { mutableStateOf(initialArea) }
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var isCustomCategory by remember { mutableStateOf(false) }
    var customCategoryText by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var videoUrlsList by remember { mutableStateOf<List<String>>(emptyList()) }
    var imagesList by remember(imageBase64) {
        mutableStateOf(listOfNotNull(imageBase64.takeIf { it.isNotBlank() }))
    }

    var showQuickAddArea by remember { mutableStateOf(false) }
    var showQuickAddCategory by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Save Area Photo & Notes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Swipe 👉 to embed videos or upload more photos",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Multi-Media Swipe Carousel (Photos + Embed Video Link slide + Upload slide)
                    MultiMediaSwipeCarousel(
                        images = imagesList,
                        videoUrl = videoUrl,
                        videoUrls = videoUrlsList,
                        onImagesChanged = { imagesList = it },
                        onVideoUrlChanged = { videoUrl = it },
                        onVideoUrlsChanged = { videoUrlsList = it },
                        heightDp = 270,
                        isEditable = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 1. House Area Selection with inline Add Area option
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Room / Area:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { showQuickAddArea = true },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("New Area", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allAreas.forEach { area ->
                            val isSelected = selectedAreaName.equals(area.name, ignoreCase = true)
                            val areaColor = parseAreaColor(area.colorHex)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) areaColor else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clickable { selectedAreaName = area.name }
                                    .padding(vertical = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = getAreaIcon(area.iconName),
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else areaColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = area.name,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Add Area button right in the scrollbar
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier
                                .clickable { showQuickAddArea = true }
                                .padding(vertical = 2.dp)
                                .testTag("btn_dialog_add_area")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("+ Add Area", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 2. Category Option with inline Add Category
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Category / Purpose:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { showQuickAddCategory = true },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("New Category", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allCategories.forEach { cat ->
                            val isSelected = !isCustomCategory && selectedCategory.equals(cat, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    isCustomCategory = false
                                    selectedCategory = cat
                                },
                                label = { Text(cat, style = MaterialTheme.typography.bodySmall) },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }

                        // Add Category Chip inside dialog
                        FilterChip(
                            selected = false,
                            onClick = { showQuickAddCategory = true },
                            label = { Text("+ Add Category", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("btn_dialog_add_category")
                        )

                        // Custom Category Chip
                        FilterChip(
                            selected = isCustomCategory,
                            onClick = { isCustomCategory = true },
                            label = { Text("+ Custom", style = MaterialTheme.typography.bodySmall) },
                            leadingIcon = if (isCustomCategory) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null
                        )
                    }

                    if (isCustomCategory) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customCategoryText,
                            onValueChange = { customCategoryText = it },
                            label = { Text("Enter Custom Category") },
                            placeholder = { Text("e.g. Electrical, Garden tools, Roof inspection") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("photo_custom_category_input"),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 3. Caption / Title
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = { Text("Photo Title / Caption (Optional)") },
                        placeholder = { Text("e.g. Refrigerator model plate, Water filter replacement...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photo_caption_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4. Notes Option (Single photo note with multi-photo freedom)
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes & Specifications") },
                        placeholder = { Text("Write detailed observations, serial numbers, replacement dates, repair instructions, paint codes, measurements...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photo_notes_input"),
                        shape = RoundedCornerShape(12.dp),
                        minLines = 3,
                        maxLines = 6
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val finalCat = if (isCustomCategory && customCategoryText.isNotBlank()) {
                                customCategoryText.trim()
                            } else {
                                selectedCategory
                            }
                            val finalVideo = videoUrlsList.firstOrNull() ?: videoUrl.trim()
                            onSave(selectedAreaName, caption, finalCat, notes, finalVideo, imagesList, videoUrlsList)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_photo_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Photo Note")
                    }
                }
            }
        }
    }

    if (showQuickAddArea) {
        AddHouseAreaQuickDialog(
            onDismiss = { showQuickAddArea = false },
            onAddArea = { name, icon, color ->
                onAddArea(name, icon, color)
                selectedAreaName = name
                showQuickAddArea = false
            }
        )
    }

    if (showQuickAddCategory) {
        AddCategoryDialog(
            onDismiss = { showQuickAddCategory = false },
            onAddCategory = { cat ->
                onAddCategory(cat)
                isCustomCategory = false
                selectedCategory = cat
                showQuickAddCategory = false
            }
        )
    }
}

@Composable
private fun PhotoNotesInfoDialog(
    photo: AreaPhoto,
    dateFormatted: String,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.72f)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Photo Notes & Specs",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${photo.area} • ${photo.category.ifBlank { "General" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close notes")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (photo.caption.isNotBlank()) {
                        Text(
                            text = photo.caption,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            if (photo.notes.isNotBlank()) {
                                SelectionContainer {
                                    Text(
                                        text = photo.notes,
                                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Notes,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "No notes added yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Tap 'Edit Notes' to add instructions, active ingredients, model numbers or specs.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Metadata chips: date, photos count, videos count
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = "📅 $dateFormatted",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        if (photo.getAllVideoUrls().isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFE50914).copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "🎬 ${photo.getAllVideoUrls().size} Video Link(s)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFE50914),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Close")
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onEdit()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (photo.notes.isNotBlank()) "Edit Notes" else "Add Notes")
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoDetailDialog(
    photo: AreaPhoto,
    allAreas: List<HouseArea>,
    allCategories: List<String> = AreaPhoto.DEFAULT_CATEGORIES,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onUpdate: (AreaPhoto, String?) -> Unit,
    onOpenAi: (AreaPhoto) -> Unit = {},
    onAddArea: (name: String, icon: String, color: String) -> Unit = { _, _, _ -> },
    onAddCategory: (category: String) -> Unit = {}
) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }
    var isEditingPhoto by remember { mutableStateOf(false) }
    var currentImages by remember(photo.id) { mutableStateOf(photo.getAllImages()) }
    var currentVideoUrls by remember(photo.id) { mutableStateOf(photo.getAllVideoUrls()) }
    var currentVideoUrl by remember(photo.id) { mutableStateOf(photo.getPrimaryVideoUrl()) }
    var activeMedia by remember(photo.id) {
        mutableStateOf<CarouselActiveMedia>(
            CarouselActiveMedia.Photo(index = 0, total = photo.getAllImages().size)
        )
    }

    var showQuickAddArea by remember { mutableStateOf(false) }
    var showQuickAddCategory by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showNotesInfoDialog by remember { mutableStateOf(false) }

    // Edit states keyed by photo.id so media updates never wipe text edits in progress
    var editArea by remember(photo.id) { mutableStateOf(photo.area) }
    var editCategory by remember(photo.id) { mutableStateOf(photo.category.ifBlank { "General" }) }
    var editCaption by remember(photo.id) { mutableStateOf(photo.caption) }
    var editNotes by remember(photo.id) { mutableStateOf(photo.notes) }
    var editVideoUrl by remember(photo.id) { mutableStateOf(photo.getPrimaryVideoUrl()) }

    val buildUpdatedMediaPhoto: (List<String>, List<String>) -> AreaPhoto = { imgs, vids ->
        val cleanVids = vids.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(20)
        val primaryVid = cleanVids.firstOrNull() ?: ""
        photo.copy(
            area = editArea,
            category = editCategory.ifBlank { "General" },
            caption = editCaption.trim(),
            notes = editNotes.trim(),
            imagesBase64 = imgs,
            imageBase64 = imgs.firstOrNull() ?: "",
            videoUrls = cleanVids,
            videoUrl = primaryVid
        )
    }

    val removePhotoAt: (Int) -> Unit = { idx ->
        if (currentImages.size > 1 && idx in currentImages.indices) {
            val updatedImages = currentImages.toMutableList().apply { removeAt(idx) }
            currentImages = updatedImages
            onUpdate(
                buildUpdatedMediaPhoto(updatedImages, currentVideoUrls),
                "Photo removed from note (${updatedImages.size} remaining)"
            )
        }
    }

    val removeVideoAt: (Int) -> Unit = { idx ->
        if (idx in currentVideoUrls.indices) {
            val removedUrl = currentVideoUrls[idx]
            val updatedVideos = currentVideoUrls.toMutableList().apply { removeAt(idx) }
            currentVideoUrls = updatedVideos
            currentVideoUrl = updatedVideos.firstOrNull() ?: ""
            if (editVideoUrl.trim().equals(removedUrl.trim(), ignoreCase = true) ||
                !updatedVideos.any { it.trim().equals(editVideoUrl.trim(), ignoreCase = true) }
            ) {
                editVideoUrl = currentVideoUrl
            }
            onUpdate(
                buildUpdatedMediaPhoto(currentImages, updatedVideos),
                "Video link removed from note"
            )
        }
    }

    val bitmap: Bitmap? = remember(photo.imageBase64) {
        ImageUtils.base64ToBitmap(photo.imageBase64)
    }

    val areaConfig = allAreas.firstOrNull { it.name.equals(photo.area, ignoreCase = true) }
    val areaColor = parseAreaColor(areaConfig?.colorHex ?: "#0E736F")

    val dateFormatted = remember(photo.createdAt) {
        photo.createdAt?.toDate()?.let {
            SimpleDateFormat("MMMM dd, yyyy • hh:mm a", Locale.getDefault()).format(it)
        } ?: "Saved photo"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Area Badge
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = areaColor.copy(alpha = 0.15f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = getAreaIcon(areaConfig?.iconName ?: "home"),
                                    contentDescription = null,
                                    tint = areaColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = photo.area,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                    color = areaColor
                                )
                            }
                        }

                        // Category Badge
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Category,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = photo.category.ifBlank { "General" },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        // Header AI Lens Shortcut Button
                        FilledTonalButton(
                            onClick = { onOpenAi(photo) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(28.dp)
                                .testTag("photo_detail_lens_header_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Lens", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!isEditing) {
                    // VIEW MODE: Carousel dynamically expands to fill all available space (Enlarged Photo, NO GAPS)
                    MultiMediaSwipeCarousel(
                        images = currentImages,
                        videoUrl = currentVideoUrl,
                        videoUrls = currentVideoUrls,
                        onImagesChanged = { updatedImages ->
                            val wasRemoved = updatedImages.size < currentImages.size
                            currentImages = updatedImages
                            onUpdate(
                                photo.copy(
                                    imagesBase64 = updatedImages,
                                    imageBase64 = updatedImages.firstOrNull() ?: ""
                                ),
                                if (wasRemoved) "Photo removed from note (${updatedImages.size} remaining)" else "Photos updated! 📸"
                            )
                        },
                        onVideoUrlsChanged = { updatedVideos ->
                            val wasRemoved = updatedVideos.size < currentVideoUrls.size
                            currentVideoUrls = updatedVideos
                            currentVideoUrl = updatedVideos.firstOrNull() ?: ""
                            editVideoUrl = currentVideoUrl
                            onUpdate(
                                photo.copy(
                                    videoUrls = updatedVideos,
                                    videoUrl = currentVideoUrl
                                ),
                                if (wasRemoved) "Video link removed from note" else "Video links updated! 🎬"
                            )
                        },
                        onVideoUrlChanged = { newUrl ->
                            val cleanUrl = newUrl.trim()
                            if (cleanUrl.isNotBlank() && !currentVideoUrls.contains(cleanUrl)) {
                                val updated = (currentVideoUrls + cleanUrl).distinct().take(20)
                                currentVideoUrls = updated
                                currentVideoUrl = updated.firstOrNull() ?: ""
                                editVideoUrl = currentVideoUrl
                                onUpdate(
                                    photo.copy(
                                        videoUrl = currentVideoUrl,
                                        videoUrls = updated
                                    ),
                                    "Video link added! 🎬"
                                )
                            }
                        },
                        onActiveMediaChanged = { activeMedia = it },
                        modifier = Modifier.weight(1f),
                        fillAvailableHeight = true,
                        isEditable = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Compact Footer Block: Title, Date, and Action Icons grouped together with ZERO GAP
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Title & Date Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = photo.caption.ifBlank { "${photo.area} Photo" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = dateFormatted,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Sleek Action Icons Bar (Placed directly under title and date with 6dp spacing - no empty gap!)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Info / Notes Button (User requested: "For notes, give a button(info)")
                            FilledTonalIconButton(
                                onClick = { showNotesInfoDialog = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("photo_info_notes_button"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (photo.notes.isNotBlank()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (photo.notes.isNotBlank()) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (photo.notes.isNotBlank()) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(8.dp)
                                            )
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "Photo Notes & Specs",
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            // 2. AI Lens & Search Icon (User requested: "For others, just give icons")
                            FilledTonalIconButton(
                                onClick = { onOpenAi(photo) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("detail_photo_ai_lens_button"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Lens & Search",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // 3. Edit Icon
                            FilledTonalIconButton(
                                onClick = { isEditing = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("edit_photo_details_button"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Details & Links",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // 4. Share Icon
                            FilledTonalIconButton(
                                onClick = { showShareDialog = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("share_photo_details_button"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share Photo & Links",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // 5. Delete Icon
                            IconButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("delete_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Move to Recycle Bin",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                } else {
                    // EDIT MODE: Scrollable form with fields
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        MultiMediaSwipeCarousel(
                            images = currentImages,
                            videoUrl = currentVideoUrl,
                            videoUrls = currentVideoUrls,
                            onImagesChanged = { updatedImages ->
                                val wasRemoved = updatedImages.size < currentImages.size
                                currentImages = updatedImages
                                onUpdate(
                                    buildUpdatedMediaPhoto(updatedImages, currentVideoUrls),
                                    if (wasRemoved) "Photo removed from note (${updatedImages.size} remaining)" else "Photos updated! 📸"
                                )
                            },
                            onVideoUrlsChanged = { updatedVideos ->
                                val wasRemoved = updatedVideos.size < currentVideoUrls.size
                                currentVideoUrls = updatedVideos
                                currentVideoUrl = updatedVideos.firstOrNull() ?: ""
                                if (!updatedVideos.any { it.trim().equals(editVideoUrl.trim(), ignoreCase = true) }) {
                                    editVideoUrl = currentVideoUrl
                                }
                                onUpdate(
                                    buildUpdatedMediaPhoto(currentImages, updatedVideos),
                                    if (wasRemoved) "Video link removed from note" else "Video links updated! 🎬"
                                )
                            },
                            onVideoUrlChanged = { newUrl ->
                                val cleanUrl = newUrl.trim()
                                if (cleanUrl.isNotBlank() && !currentVideoUrls.contains(cleanUrl)) {
                                    val updated = (currentVideoUrls + cleanUrl).distinct().take(20)
                                    currentVideoUrls = updated
                                    currentVideoUrl = updated.firstOrNull() ?: ""
                                    editVideoUrl = cleanUrl
                                    onUpdate(
                                        buildUpdatedMediaPhoto(currentImages, updated),
                                        "Video link added! 🎬"
                                    )
                                }
                            },
                            onActiveMediaChanged = { activeMedia = it },
                            heightDp = 240,
                            fillAvailableHeight = false,
                            isEditable = true
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Manage Individual Photos Strip in Edit Mode
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Photos in This Note (${currentImages.size}/10)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (currentImages.size == 1) {
                                    Text(
                                        text = "Add another photo above to replace/remove",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                currentImages.forEachIndexed { idx, imgBase64 ->
                                    val thumbBitmap = remember(imgBase64) { ImageUtils.base64ToBitmap(imgBase64) }
                                    Box(
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        if (thumbBitmap != null) {
                                            Image(
                                                bitmap = thumbBitmap.asImageBitmap(),
                                                contentDescription = "Photo ${idx + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color.Black.copy(alpha = 0.72f),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(4.dp)
                                        ) {
                                            Text(
                                                text = if (idx == 0) "#1 Cover" else "#${idx + 1}",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (currentImages.size > 1) {
                                            IconButton(
                                                onClick = { removePhotoAt(idx) },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(36.dp)
                                                    .padding(2.dp)
                                                    .background(Color(0xFFD32F2F).copy(alpha = 0.90f), CircleShape)
                                                    .testTag("edit_delete_photo_$idx")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete photo ${idx + 1}",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Edit Category & Notes",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Category Chips with + Add Category
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Category:",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            TextButton(
                                onClick = { showQuickAddCategory = true },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("New", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allCategories.forEach { cat ->
                                val isSelected = editCategory.equals(cat, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { editCategory = cat },
                                    label = { Text(cat, style = MaterialTheme.typography.bodySmall) },
                                    leadingIcon = if (isSelected) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = { showQuickAddCategory = true },
                                label = { Text("+ Add Category", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold) },
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Room / Area Chips with + Add Area
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Room / Area:",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            TextButton(
                                onClick = { showQuickAddArea = true },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("New", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allAreas.forEach { area ->
                                val isSelected = editArea.equals(area.name, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { editArea = area.name },
                                    label = { Text(area.name, style = MaterialTheme.typography.bodySmall) }
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = { showQuickAddArea = true },
                                label = { Text("+ Add Area", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold) },
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = editCaption,
                            onValueChange = { editCaption = it },
                            label = { Text("Caption / Title") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = editNotes,
                            onValueChange = { editNotes = it },
                            label = { Text("Photo Notes") },
                            placeholder = { Text("Write detailed instructions, measurements, serial codes...") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            minLines = 3,
                            maxLines = 6
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Multi-Video Link Manager in Edit Mode (Up to 20 links)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Embedded Videos (${currentVideoUrls.size}/20):",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Tap Full Screen to expand ⛶",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF38BDF8)
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Existing Video Link Rows with dedicated Delete button per link
                            if (currentVideoUrls.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    currentVideoUrls.forEachIndexed { idx, url ->
                                        val isSelected = editVideoUrl.trim().equals(url.trim(), ignoreCase = true) ||
                                            (editVideoUrl.isBlank() && idx == 0)
                                        val photoHelper = remember(url) { AreaPhoto(videoUrl = url) }
                                        val badgeColor = when {
                                            photoHelper.isYouTube(url) -> Color(0xFFE50914)
                                            photoHelper.isInstagram(url) -> Color(0xFFC13584)
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) {
                                                badgeColor.copy(alpha = 0.14f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                            },
                                            border = if (isSelected) BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f)) else null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { editVideoUrl = url }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = badgeColor
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.PlayArrow,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            text = "#${idx + 1} ${photoHelper.getVideoPlatformName(url)}",
                                                            color = Color.White,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = url,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = { removeVideoAt(idx) },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("edit_delete_link_$idx")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Delete link ${idx + 1}",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            // Add New Video Link Input Field (Up to 20 links)
                            var newLinkDraft by remember(photo.id) { mutableStateOf("") }
                            if (currentVideoUrls.size < 20) {
                                OutlinedTextField(
                                    value = newLinkDraft,
                                    onValueChange = { newLinkDraft = it },
                                    label = { Text("Paste Video Link (YouTube / Instagram)") },
                                    placeholder = { Text("https://www.youtube.com/... or https://www.instagram.com/reel/...") },
                                    trailingIcon = {
                                        if (newLinkDraft.isNotBlank()) {
                                            IconButton(
                                                onClick = {
                                                    val trimmed = newLinkDraft.trim()
                                                    if (trimmed.isNotBlank() && !currentVideoUrls.contains(trimmed)) {
                                                        val updated = (currentVideoUrls + trimmed).take(20)
                                                        currentVideoUrls = updated
                                                        currentVideoUrl = updated.firstOrNull() ?: ""
                                                        editVideoUrl = trimmed
                                                        newLinkDraft = ""
                                                        onUpdate(
                                                            buildUpdatedMediaPhoto(currentImages, updated),
                                                            "Video link added! 🎬"
                                                        )
                                                    }
                                                }
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "Add video link", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("edit_photo_video_url_input"),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFB71C1C),
                                        modifier = Modifier.clickable {
                                            newLinkDraft = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
                                        }
                                    ) {
                                        Text("+ YouTube Demo", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF4A148C),
                                        modifier = Modifier.clickable {
                                            newLinkDraft = "https://www.instagram.com/reel/C3b4Z0s/"
                                        }
                                    ) {
                                        Text("+ Reel Demo", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                                    }
                                    if (newLinkDraft.isNotBlank()) {
                                        Button(
                                            onClick = {
                                                val trimmed = newLinkDraft.trim()
                                                if (trimmed.isNotBlank() && !currentVideoUrls.contains(trimmed)) {
                                                    val updated = (currentVideoUrls + trimmed).take(20)
                                                    currentVideoUrls = updated
                                                    currentVideoUrl = updated.firstOrNull() ?: ""
                                                    editVideoUrl = trimmed
                                                    newLinkDraft = ""
                                                    onUpdate(
                                                        buildUpdatedMediaPhoto(currentImages, updated),
                                                        "Video link added! 🎬"
                                                    )
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text("Attach", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            val previewVideo = editVideoUrl.takeIf { sel ->
                                sel.isNotBlank() && currentVideoUrls.any { it.trim().equals(sel.trim(), ignoreCase = true) }
                            } ?: currentVideoUrls.firstOrNull() ?: ""
                            if (previewVideo.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                EmbeddedVideoPlayer(
                                    videoUrl = previewVideo,
                                    heightDp = 420,
                                    showExternalButton = true
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                editArea = photo.area
                                editCategory = photo.category.ifBlank { "General" }
                                editCaption = photo.caption
                                editNotes = photo.notes
                                currentImages = photo.getAllImages()
                                currentVideoUrls = photo.getAllVideoUrls()
                                currentVideoUrl = photo.getPrimaryVideoUrl()
                                editVideoUrl = currentVideoUrl
                                isEditing = false
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                val finalVideos = currentVideoUrls.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(20)
                                val finalPrimaryVideo = finalVideos.firstOrNull() ?: ""
                                currentVideoUrl = finalPrimaryVideo
                                editVideoUrl = finalPrimaryVideo
                                onUpdate(
                                    photo.copy(
                                        area = editArea,
                                        category = editCategory.ifBlank { "General" },
                                        caption = editCaption.trim(),
                                        notes = editNotes.trim(),
                                        videoUrl = finalPrimaryVideo,
                                        videoUrls = finalVideos,
                                        imagesBase64 = currentImages,
                                        imageBase64 = currentImages.firstOrNull() ?: ""
                                    ),
                                    "Photo notes & details updated! 📝"
                                )
                                isEditing = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_photo_changes_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Changes")
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        val currentActive = activeMedia
        when {
            // Case 1: Viewing a specific photo inside a multi-photo note
            currentActive is CarouselActiveMedia.Photo && currentImages.size > 1 -> {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete Photo or Whole Note?")
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "You are viewing Photo ${currentActive.index + 1} of ${currentImages.size}. Delete only this photo, or move the entire Photo Note to Recycle Bin?"
                            )
                            Button(
                                onClick = {
                                    showDeleteConfirm = false
                                    removePhotoAt(currentActive.index)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("confirm_delete_single_photo"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete Only Photo ${currentActive.index + 1}")
                            }
                            OutlinedButton(
                                onClick = {
                                    showDeleteConfirm = false
                                    onDelete()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("confirm_delete_entire_note"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Move Entire Photo Note to Recycle Bin")
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
            // Case 2: Viewing a specific video/reel link inside the note
            currentActive is CarouselActiveMedia.Video && currentActive.index in currentVideoUrls.indices -> {
                val platformName = remember(currentActive.url) { AreaPhoto(videoUrl = currentActive.url).getVideoPlatformName(currentActive.url) }
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete Link or Whole Note?")
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "You are viewing $platformName link #${currentActive.index + 1}. Delete only this link, or move the entire Photo Note to Recycle Bin?"
                            )
                            Button(
                                onClick = {
                                    showDeleteConfirm = false
                                    removeVideoAt(currentActive.index)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("confirm_delete_single_link"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete Only Link #${currentActive.index + 1}")
                            }
                            OutlinedButton(
                                onClick = {
                                    showDeleteConfirm = false
                                    onDelete()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("confirm_delete_entire_note"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Move Entire Photo Note to Recycle Bin")
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
            // Case 3: Note has 1 photo + video links attached
            currentVideoUrls.isNotEmpty() -> {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Manage Links or Delete Note?")
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "This photo note has ${currentImages.size} photo and ${currentVideoUrls.size} embedded link(s). You can remove links individually or move the entire note to Recycle Bin."
                            )
                            if (currentVideoUrls.size == 1) {
                                Button(
                                    onClick = {
                                        showDeleteConfirm = false
                                        removeVideoAt(0)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("confirm_delete_single_link"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Delete Only Embedded Link")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        showDeleteConfirm = false
                                        isEditing = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Choose Links to Delete (${currentVideoUrls.size})")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    showDeleteConfirm = false
                                    onDelete()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("confirm_delete_entire_note"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Move Entire Photo Note to Recycle Bin")
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
            // Case 4: Single photo, no links -> move photo note to Recycle Bin
            else -> {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Move to Recycle Bin")
                        }
                    },
                    text = { Text("Move this photo note from ${photo.area} to the Recycle Bin? You can restore it anytime whenever you need it.") },
                    confirmButton = {
                        Button(
                            onClick = {
                                showDeleteConfirm = false
                                onDelete()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Move to Recycle Bin")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }

    // Share Photo Dialog with options to include media/links
    if (showShareDialog) {
        SharePhotoDialog(
            photo = photo.copy(
                videoUrls = currentVideoUrls,
                videoUrl = currentVideoUrl,
                imagesBase64 = currentImages,
                imageBase64 = currentImages.firstOrNull() ?: "",
                caption = editCaption,
                notes = editNotes,
                area = editArea,
                category = editCategory
            ),
            onDismiss = { showShareDialog = false }
        )
    }

    // Photo Notes & Details Info Dialog (Requested via (info) button)
    if (showNotesInfoDialog) {
        PhotoNotesInfoDialog(
            photo = photo.copy(
                caption = editCaption,
                notes = editNotes,
                area = editArea,
                category = editCategory,
                videoUrls = currentVideoUrls
            ),
            dateFormatted = dateFormatted,
            onEdit = {
                showNotesInfoDialog = false
                isEditing = true
            },
            onDismiss = { showNotesInfoDialog = false }
        )
    }

    if (showQuickAddArea) {
        AddHouseAreaQuickDialog(
            onDismiss = { showQuickAddArea = false },
            onAddArea = { name, icon, color ->
                onAddArea(name, icon, color)
                editArea = name
                showQuickAddArea = false
            }
        )
    }

    if (showQuickAddCategory) {
        AddCategoryDialog(
            onDismiss = { showQuickAddCategory = false },
            onAddCategory = { cat ->
                onAddCategory(cat)
                editCategory = cat
                showQuickAddCategory = false
            }
        )
    }
}

@Composable
private fun EmptyPhotosPlaceholder(
    selectedArea: String?,
    selectedCategory: String?,
    onPickPhoto: () -> Unit
) {
    val areaText = if (selectedArea.isNullOrBlank() || selectedArea.equals("All", ignoreCase = true)) {
        "your house"
    } else {
        selectedArea
    }

    val catText = if (selectedCategory.isNullOrBlank() || selectedCategory.equals("All", ignoreCase = true)) {
        ""
    } else {
        " in category '$selectedCategory'"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "No photos for $areaText$catText yet",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Keep visual records with categories & detailed notes for appliances, maintenance, paint codes, pantry layouts, and repairs. Use AI Lens to analyze any photo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onPickPhoto,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("empty_state_add_photo_button")
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add First Photo")
            }
        }
    }
}

private fun parseAreaColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        Color(0xFF0E736F)
    }
}

private fun getAreaIcon(iconName: String): ImageVector {
    return when (iconName.lowercase()) {
        "kitchen" -> Icons.Default.Kitchen
        "living_room" -> Icons.Default.Weekend
        "bedroom" -> Icons.Default.Bed
        "bathroom" -> Icons.Default.Bathtub
        "yard" -> Icons.Default.Yard
        "garage" -> Icons.Default.Garage
        "laundry" -> Icons.Default.LocalLaundryService
        else -> Icons.Default.Home
    }
}

@Composable
fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onAddCategory: (String) -> Unit
) {
    var categoryName by remember { mutableStateOf("") }
    val quickSuggestions = listOf(
        "Medicine", "Bills & Receipts", "Maintenance", "Paint & Colors",
        "Plants & Garden", "Tools & Hardware", "Electronics & Specs", "HVAC & Filters",
        "Plumbing", "Electrical", "Warranties", "Appliance Manuals"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Category,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add New Category", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        },
        text = {
            Column {
                Text(
                    text = "Create a custom category to organize photos, embedded videos, and maintenance records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { categoryName = it },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Medicine, Paint Codes") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_new_category_name"),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Quick suggestions:",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSuggestions.forEach { suggestion ->
                        SuggestionChip(
                            onClick = { categoryName = suggestion },
                            label = { Text(suggestion, fontSize = 12.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (categoryName.isNotBlank()) {
                        onAddCategory(categoryName.trim())
                    }
                },
                enabled = categoryName.isNotBlank(),
                modifier = Modifier.testTag("btn_confirm_add_category"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Add Category")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddHouseAreaQuickDialog(
    onDismiss: () -> Unit,
    onAddArea: (name: String, icon: String, color: String) -> Unit
) {
    var areaName by remember { mutableStateOf("") }
    val colorOptions = listOf(
        "#0E736F", "#E65100", "#1E88E5", "#7B1FA2",
        "#43A047", "#546E7A", "#C2185B", "#F57C00", "#00897B", "#5C6BC0"
    )
    var selectedColor by remember { mutableStateOf(colorOptions.first()) }
    val iconOptions = listOf(
        Pair("home", Icons.Default.Home),
        Pair("kitchen", Icons.Default.Kitchen),
        Pair("bedroom", Icons.Default.Bed),
        Pair("bathroom", Icons.Default.Bathtub),
        Pair("living_room", Icons.Default.Weekend),
        Pair("yard", Icons.Default.Yard),
        Pair("garage", Icons.Default.Garage),
        Pair("laundry", Icons.Default.LocalLaundryService)
    )
    var selectedIconName by remember { mutableStateOf("home") }
    val quickSuggestions = listOf(
        "Patio", "Balcony", "Home Office", "Basement", "Attic",
        "Garden", "Pantry", "Guest Room", "Laundry Room", "Dining Room"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add House Area", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "Add a new room or area to organize photos, checklists, and tasks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = areaName,
                    onValueChange = { areaName = it },
                    label = { Text("Area Name") },
                    placeholder = { Text("e.g. Master Bedroom, Patio") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_quick_area_name"),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Quick suggestions:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSuggestions.forEach { suggestion ->
                        SuggestionChip(
                            onClick = { areaName = suggestion },
                            label = { Text(suggestion, fontSize = 12.sp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Choose Icon:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    iconOptions.forEach { (name, icon) ->
                        val isSelected = selectedIconName == name
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(40.dp)
                                .clickable { selectedIconName = name }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = name,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Choose Color:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    colorOptions.forEach { hex ->
                        val isSelected = selectedColor == hex
                        val color = parseAreaColor(hex)
                        Surface(
                            shape = CircleShape,
                            color = color,
                            modifier = Modifier
                                .size(32.dp)
                                .clickable { selectedColor = hex }
                        ) {
                            if (isSelected) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (areaName.isNotBlank()) {
                        onAddArea(areaName.trim(), selectedIconName, selectedColor)
                    }
                },
                enabled = areaName.isNotBlank(),
                modifier = Modifier.testTag("btn_confirm_quick_add_area"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Add Area")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

