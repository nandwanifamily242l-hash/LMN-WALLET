package com.example.ui.checklist

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ChecklistItem
import com.example.data.model.SharedChecklist
import com.example.data.model.SharedChecklistItem
import com.example.ui.components.CategoryManageItem
import com.example.ui.components.EditCategoryDialog
import com.example.ui.components.ImageUtils
import com.example.ui.components.ManageCategoriesDialog
import com.example.viewmodel.TaskViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun ChecklistView(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val checklistState by viewModel.checklistItemsState.collectAsState()
    val customCategories by viewModel.checklistCategoriesState.collectAsState()
    val userCategoryPrefs by viewModel.userCategoryPrefsState.collectAsState()
    val selectedCategory by viewModel.selectedChecklistCategory.collectAsState()

    val joinedSharedBoards by viewModel.joinedSharedChecklistsState.collectAsState()
    val activeSharedId by viewModel.activeSharedChecklistId.collectAsState()
    val activeSharedBoard by viewModel.activeSharedChecklistBoard.collectAsState()
    val activeSharedItemsState by viewModel.activeSharedChecklistItemsState.collectAsState()
    val justCreatedShareBoard by viewModel.justCreatedShareBoard.collectAsState()
    val isCreatingShareLink by viewModel.isCreatingShareLink.collectAsState()

    val currentUid = remember { Firebase.auth.currentUser?.uid ?: "" }
    val isSharedMode = !activeSharedId.isNullOrBlank() && activeSharedBoard != null
    val isSharedOwner = isSharedMode && activeSharedBoard?.ownerId == currentUid
    val canMarkItems = if (!isSharedMode) true else (isSharedOwner || (activeSharedBoard?.isActive == true && activeSharedBoard?.allowMark == true))
    val canAddEditItems = if (!isSharedMode) true else (isSharedOwner || (activeSharedBoard?.isActive == true && activeSharedBoard?.allowAddEdit == true))

    val personalItems = (checklistState as? UiState.Success)?.data ?: emptyList()
    val sharedRawItems = (activeSharedItemsState as? UiState.Success)?.data ?: emptyList()

    val activeChecklistState: UiState<List<ChecklistItem>> = if (!isSharedMode) {
        checklistState
    } else {
        when (val s = activeSharedItemsState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(s.message)
            is UiState.Success -> UiState.Success(s.data.map { it.toChecklistItem() })
        }
    }

    val allItems = (activeChecklistState as? UiState.Success)?.data ?: emptyList()

    val allCategoriesList = remember(isSharedMode, activeSharedBoard, customCategories, userCategoryPrefs, allItems) {
        if (isSharedMode && activeSharedBoard != null) {
            val boardCats = activeSharedBoard!!.categories.filter { it.isNotBlank() }
            val itemCats = allItems.map { it.category }.filter { it.isNotBlank() }
            (boardCats + itemCats)
                .ifEmpty { listOf("General") }
                .distinctBy { it.lowercase() }
        } else {
            val hiddenDefaults = userCategoryPrefs.hiddenChecklistDefaults
            val visibleDefaults = ChecklistItem.DEFAULT_CATEGORIES.filterNot { def ->
                hiddenDefaults.any { it.equals(def, ignoreCase = true) }
            }
            val customNames = customCategories.map { it.name }.filter { it.isNotBlank() }
            val itemCategories = allItems.map { it.category }.filter { it.isNotBlank() }
            (visibleDefaults + customNames + itemCategories)
                .distinctBy { it.lowercase() }
        }
    }

    val isAllSelected = selectedCategory.isNullOrBlank() || selectedCategory.equals("All", ignoreCase = true)

    // UI states
    var collapsedCategories by remember { mutableStateOf(setOf<String>()) }
    var isAddCategoryDialogOpen by remember { mutableStateOf(false) }
    var isManageCategoriesOpen by remember { mutableStateOf(false) }
    var editingCategoryItem by remember { mutableStateOf<CategoryManageItem?>(null) }
    var addOptionTargetCategory by remember { mutableStateOf<String?>(null) }
    var textNoteTargetCategory by remember { mutableStateOf<String?>(null) }
    var pendingPickedBase64List by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingTargetCategory by remember { mutableStateOf("General") }
    var isProcessingImages by remember { mutableStateOf(false) }
    var activeDetailItem by remember { mutableStateOf<ChecklistItem?>(null) }

    // Sharing / Link Dialog states
    var createShareInitialScope by remember { mutableStateOf<String?>(null) }
    var shareReadyBoard by remember { mutableStateOf<SharedChecklist?>(null) }
    var isOpenLinkDialogOpen by remember { mutableStateOf(false) }
    var isSharedSettingsOpen by remember { mutableStateOf(false) }

    // Multi-photo Picker (Gallery)
    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            isProcessingImages = true
            coroutineScope.launch {
                val base64List = uris.mapNotNull { uri ->
                    ImageUtils.uriToBase64(context, uri, maxDimension = 750).takeIf { it.isNotBlank() }
                }
                isProcessingImages = false
                if (base64List.isNotEmpty()) {
                    pendingPickedBase64List = base64List
                } else {
                    viewModel.reportMessage("Could not load selected image(s). Please try another photo.")
                }
            }
        }
    }

    fun resolveTargetCategory(targetCategory: String?): String =
        if (!targetCategory.isNullOrBlank() && !targetCategory.equals("All", ignoreCase = true)) {
            targetCategory
        } else {
            "General"
        }

    fun launchPhotoPickerForCategory(targetCategory: String?) {
        if (!canAddEditItems) return
        pendingTargetCategory = resolveTargetCategory(targetCategory)
        multiPhotoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun openTextNoteDialogForCategory(targetCategory: String?) {
        if (!canAddEditItems) return
        textNoteTargetCategory = resolveTargetCategory(targetCategory)
    }

    fun openAddOptionChooser(targetCategory: String?) {
        if (!canAddEditItems) return
        addOptionTargetCategory = resolveTargetCategory(targetCategory)
    }

    // Build ordered category sections to display
    val displayedSections = remember(allItems, customCategories, activeSharedBoard, isSharedMode, selectedCategory, allCategoriesList) {
        val itemsByCategory = allItems.groupBy { it.category.ifBlank { "General" } }
        val customCategoryNames = if (isSharedMode) {
            (activeSharedBoard?.categories ?: emptyList()).map { it.trim() }.toSet()
        } else {
            customCategories.map { it.name.trim() }.toSet()
        }

        val categoriesToShow = if (!isAllSelected && selectedCategory != null) {
            listOf(selectedCategory!!)
        } else {
            allCategoriesList.filter { cat ->
                itemsByCategory.containsKey(cat) ||
                    itemsByCategory.keys.any { it.equals(cat, ignoreCase = true) } ||
                    customCategoryNames.any { it.equals(cat, ignoreCase = true) }
            }
        }

        categoriesToShow.map { catName ->
            val matchingItems = allItems.filter {
                it.category.ifBlank { "General" }.equals(catName, ignoreCase = true)
            }.sortedWith(
                compareBy<ChecklistItem> { it.checked }
                    .thenBy { if (it.checked) it.checkedAtMillis else -(it.createdAt?.toDate()?.time ?: 0L) }
            )
            catName to matchingItems
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 0. Personal vs Shared Checklists Switcher Strip + Open Link
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !isSharedMode,
                    onClick = { viewModel.selectSharedChecklist(null) },
                    label = { Text("My Checklist", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = {
                        Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    modifier = Modifier.testTag("checklist_tab_personal")
                )

                joinedSharedBoards.forEach { board ->
                    val selected = isSharedMode && activeSharedId == board.shareCode
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectSharedChecklist(board.shareCode) },
                        label = { Text(board.title, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        modifier = Modifier.testTag("checklist_shared_chip_${board.shareCode}")
                    )
                }

                FilterChip(
                    selected = false,
                    onClick = { isOpenLinkDialogOpen = true },
                    label = { Text("+ Open Link / Code", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = {
                        Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("checklist_open_link_chip")
                )
            }

            if (isSharedMode && activeSharedBoard != null) {
                SharedBoardBannerCard(
                    board = activeSharedBoard!!,
                    isOwner = isSharedOwner,
                    onShareClick = { shareReadyBoard = activeSharedBoard },
                    onSettingsClick = { isSharedSettingsOpen = true },
                    onMakePublicClick = {
                        viewModel.setSharedChecklistPublic(activeSharedBoard!!.shareCode, true)
                    },
                    onLeaveClick = { viewModel.leaveSharedChecklist(activeSharedBoard!!.shareCode) }
                )
            }

            // 1. Horizontal Category Filter Chips + Add Category
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = isAllSelected,
                    onClick = { viewModel.selectChecklistCategory("All") },
                    label = { Text("All (${allItems.size})") },
                    leadingIcon = if (isAllSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    modifier = Modifier.testTag("checklist_category_all")
                )

                if (canAddEditItems) {
                    IconButton(
                        onClick = { isManageCategoriesOpen = true },
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .testTag("checklist_manage_categories_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit or Manage Checklist Categories",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                allCategoriesList.forEach { cat ->
                    val isCatSelected = selectedCategory.equals(cat, ignoreCase = true)
                    val catCount = allItems.count { it.category.ifBlank { "General" }.equals(cat, ignoreCase = true) }
                    FilterChip(
                        selected = isCatSelected,
                        onClick = { viewModel.selectChecklistCategory(cat) },
                        label = {
                            Text(if (catCount > 0) "$cat ($catCount)" else cat)
                        },
                        leadingIcon = if (isCatSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        modifier = Modifier.testTag("checklist_category_${cat.lowercase().replace(" ", "_")}")
                    )
                }

                if (canAddEditItems) {
                    FilterChip(
                        selected = false,
                        onClick = { isAddCategoryDialogOpen = true },
                        label = { Text("+ Add Category", fontWeight = FontWeight.SemiBold) },
                        leadingIcon = {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("checklist_add_category_chip")
                    )
                }
            }

            // 2. Summary Header + Collapse All + Add Photos Button
            val visibleItems = displayedSections.flatMap { it.second }
            val checkedCount = visibleItems.count { it.checked }
            val uncheckedCount = visibleItems.size - checkedCount
            val allCollapsed = displayedSections.isNotEmpty() && displayedSections.all { collapsedCategories.contains(it.first) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (visibleItems.isEmpty()) "Checklist • Text & Photo Notes"
                        else "$uncheckedCount to go • $checkedCount marked",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap top-left circle on any note to mark & move to bottom",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (displayedSections.size > 1) {
                        IconButton(
                            onClick = {
                                collapsedCategories = if (allCollapsed) {
                                    emptySet()
                                } else {
                                    displayedSections.map { it.first }.toSet()
                                }
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("checklist_toggle_collapse_all")
                        ) {
                            Icon(
                                imageVector = if (allCollapsed) Icons.Default.UnfoldMore else Icons.Default.UnfoldLess,
                                contentDescription = if (allCollapsed) "Expand all categories" else "Collapse all categories",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            if (isSharedMode && activeSharedBoard != null) {
                                shareReadyBoard = activeSharedBoard
                            } else {
                                createShareInitialScope = selectedCategory ?: "All"
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("checklist_share_link_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share Link", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    if (canAddEditItems) {
                        FilledTonalButton(
                            onClick = { openAddOptionChooser(selectedCategory) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("checklist_top_add_photo_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 3. Main Gallery Checklist Content
            when (val state = activeChecklistState) {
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
                    if (displayedSections.isEmpty()) {
                        EmptyChecklistPlaceholder(
                            onAddTextNote = { openTextNoteDialogForCategory(selectedCategory) },
                            onAddPhotos = { launchPhotoPickerForCategory(selectedCategory) },
                            onAddCategory = { isAddCategoryDialogOpen = true }
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 92.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("checklist_gallery_grid")
                        ) {
                            displayedSections.forEach { (categoryName, itemsInCategory) ->
                                val isCollapsed = collapsedCategories.contains(categoryName)
                                val catCheckedCount = itemsInCategory.count { it.checked }
                                val catUncheckedCount = itemsInCategory.size - catCheckedCount

                                // Collapsible Category Header spanning full width
                                item(
                                    key = "checklist_header_$categoryName",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    ChecklistCategoryHeader(
                                        categoryName = categoryName,
                                        totalCount = itemsInCategory.size,
                                        uncheckedCount = catUncheckedCount,
                                        checkedCount = catCheckedCount,
                                        isCollapsed = isCollapsed,
                                        canAddPhoto = canAddEditItems,
                                        showShareCategory = !isSharedMode,
                                        onToggleCollapse = {
                                            collapsedCategories = if (isCollapsed) {
                                                collapsedCategories - categoryName
                                            } else {
                                                collapsedCategories + categoryName
                                            }
                                        },
                                        onShareCategory = {
                                            createShareInitialScope = categoryName
                                        },
                                        onEditCategory = {
                                            val canDeleteAll = if (!isSharedMode || isSharedOwner) {
                                                true
                                            } else {
                                                sharedRawItems
                                                    .filter { it.category.ifBlank { "General" }.equals(categoryName, ignoreCase = true) }
                                                    .all { it.createdByUid == currentUid }
                                            }
                                            editingCategoryItem = CategoryManageItem(
                                                name = categoryName,
                                                itemCount = itemsInCategory.size,
                                                canDeleteWithItems = canDeleteAll
                                            )
                                        },
                                        onAddPhotoToCategory = {
                                            openAddOptionChooser(categoryName)
                                        }
                                    )
                                }

                                if (!isCollapsed) {
                                    if (itemsInCategory.isEmpty()) {
                                        item(
                                            key = "checklist_empty_$categoryName",
                                            span = { GridItemSpan(maxLineSpan) }
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 8.dp)
                                                    .clickable(enabled = canAddEditItems) {
                                                        openAddOptionChooser(categoryName)
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(16.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = if (canAddEditItems) "Tap to add text or photo note to $categoryName" else "No notes in $categoryName yet",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        items(
                                            items = itemsInCategory,
                                            key = { it.id }
                                        ) { item ->
                                            val toggleItemCheck = {
                                                if (isSharedMode && activeSharedBoard != null) {
                                                    val sharedItem = sharedRawItems.firstOrNull { it.id == item.id }
                                                    if (sharedItem != null) {
                                                        viewModel.toggleSharedChecklistItem(activeSharedBoard!!.shareCode, sharedItem)
                                                    }
                                                } else {
                                                    viewModel.toggleChecklistItem(item)
                                                }
                                            }
                                            if (item.isTextNote()) {
                                                ChecklistGalleryTextTile(
                                                    item = item,
                                                    canToggleCheck = canMarkItems,
                                                    onToggleCheck = toggleItemCheck,
                                                    onNoteClick = { activeDetailItem = item },
                                                    modifier = Modifier.animateItem()
                                                )
                                            } else {
                                                ChecklistGalleryPhotoTile(
                                                    item = item,
                                                    canToggleCheck = canMarkItems,
                                                    onToggleCheck = toggleItemCheck,
                                                    onPhotoClick = { activeDetailItem = item },
                                                    modifier = Modifier.animateItem()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Action Button for Quick Add (Text Note or Photo Note)
        if (canAddEditItems) {
            FloatingActionButton(
                onClick = { openAddOptionChooser(selectedCategory) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("fab_add_checklist_photo"),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Text Note or Photo Note")
            }
        }

        // Loading / Processing Overlay
        if (isProcessingImages || isCreatingShareLink) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black.copy(alpha = 0.45f)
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
                            Text(
                                text = if (isCreatingShareLink) "Publishing checklist link..." else "Preparing gallery photos...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }

    // Add Category Dialog
    if (isAddCategoryDialogOpen) {
        AddChecklistCategoryDialog(
            onDismiss = { isAddCategoryDialogOpen = false },
            onAddCategory = { newCategory ->
                if (isSharedMode && activeSharedBoard != null) {
                    viewModel.addSharedChecklistCategory(
                        shareId = activeSharedBoard!!.shareCode,
                        name = newCategory,
                        existingCategories = activeSharedBoard!!.categories
                    )
                } else {
                    viewModel.addChecklistCategory(newCategory)
                }
                isAddCategoryDialogOpen = false
            }
        )
    }

    // Manage Categories Dialog (Add / Rename / Delete)
    if (isManageCategoriesOpen) {
        val manageItems = remember(allCategoriesList, allItems, sharedRawItems, isSharedMode, isSharedOwner, currentUid) {
            allCategoriesList.map { cat ->
                val count = allItems.count { it.category.ifBlank { "General" }.equals(cat, ignoreCase = true) }
                val canDeleteAll = if (!isSharedMode || isSharedOwner) {
                    true
                } else {
                    sharedRawItems
                        .filter { it.category.ifBlank { "General" }.equals(cat, ignoreCase = true) }
                        .all { it.createdByUid == currentUid }
                }
                CategoryManageItem(name = cat, itemCount = count, canDeleteWithItems = canDeleteAll)
            }
        }
        ManageCategoriesDialog(
            title = if (isSharedMode) "Manage Shared Categories" else "Manage Checklist Categories",
            categories = manageItems,
            destructiveDeleteLabel = "Delete Category & Notes",
            onDismiss = { isManageCategoriesOpen = false },
            onAddCategory = { newCategory ->
                if (isSharedMode && activeSharedBoard != null) {
                    viewModel.addSharedChecklistCategory(
                        shareId = activeSharedBoard!!.shareCode,
                        name = newCategory,
                        existingCategories = activeSharedBoard!!.categories
                    )
                } else {
                    viewModel.addChecklistCategory(newCategory)
                }
            },
            onRenameCategory = { oldName, newName ->
                if (collapsedCategories.any { it.equals(oldName, ignoreCase = true) }) {
                    collapsedCategories = collapsedCategories.filterNot { it.equals(oldName, ignoreCase = true) }.toSet() + newName
                }
                if (isSharedMode && activeSharedBoard != null) {
                    viewModel.renameSharedChecklistCategory(
                        shareId = activeSharedBoard!!.shareCode,
                        oldName = oldName,
                        newName = newName,
                        existingCategories = activeSharedBoard!!.categories
                    )
                } else {
                    viewModel.renameChecklistCategory(oldName, newName)
                }
            },
            onDeleteCategory = { catName, deleteItems ->
                collapsedCategories = collapsedCategories.filterNot { it.equals(catName, ignoreCase = true) }.toSet()
                if (isSharedMode && activeSharedBoard != null) {
                    viewModel.deleteSharedChecklistCategory(
                        shareId = activeSharedBoard!!.shareCode,
                        categoryName = catName,
                        existingCategories = activeSharedBoard!!.categories,
                        deleteItems = deleteItems
                    )
                } else {
                    viewModel.deleteChecklistCategoryByName(catName, deleteItems)
                }
            }
        )
    }

    // Direct Edit Category Dialog (when tapping pencil on a section header)
    editingCategoryItem?.let { target ->
        EditCategoryDialog(
            category = target,
            existingCategories = allCategoriesList,
            destructiveDeleteLabel = "Delete Category & Notes",
            onDismiss = { editingCategoryItem = null },
            onRename = { oldName, newName ->
                editingCategoryItem = null
                if (collapsedCategories.any { it.equals(oldName, ignoreCase = true) }) {
                    collapsedCategories = collapsedCategories.filterNot { it.equals(oldName, ignoreCase = true) }.toSet() + newName
                }
                if (isSharedMode && activeSharedBoard != null) {
                    viewModel.renameSharedChecklistCategory(
                        shareId = activeSharedBoard!!.shareCode,
                        oldName = oldName,
                        newName = newName,
                        existingCategories = activeSharedBoard!!.categories
                    )
                } else {
                    viewModel.renameChecklistCategory(oldName, newName)
                }
            },
            onDelete = { catName, deleteItems ->
                editingCategoryItem = null
                collapsedCategories = collapsedCategories.filterNot { it.equals(catName, ignoreCase = true) }.toSet()
                if (isSharedMode && activeSharedBoard != null) {
                    viewModel.deleteSharedChecklistCategory(
                        shareId = activeSharedBoard!!.shareCode,
                        categoryName = catName,
                        existingCategories = activeSharedBoard!!.categories,
                        deleteItems = deleteItems
                    )
                } else {
                    viewModel.deleteChecklistCategoryByName(catName, deleteItems)
                }
            }
        )
    }

    // Choose Add Type Dialog (Text Note vs Photo Note)
    addOptionTargetCategory?.let { targetCat ->
        AddChecklistChoiceDialog(
            categoryName = targetCat,
            onDismiss = { addOptionTargetCategory = null },
            onChooseTextNote = {
                addOptionTargetCategory = null
                openTextNoteDialogForCategory(targetCat)
            },
            onChoosePhotoNote = {
                addOptionTargetCategory = null
                launchPhotoPickerForCategory(targetCat)
            }
        )
    }

    // Add Text Note Dialog
    textNoteTargetCategory?.let { initialCat ->
        AddChecklistTextNoteDialog(
            initialCategory = initialCat,
            allCategories = allCategoriesList,
            onDismiss = { textNoteTargetCategory = null },
            onAddNewCategory = { cat ->
                if (isSharedMode && activeSharedBoard != null) {
                    viewModel.addSharedChecklistCategory(
                        shareId = activeSharedBoard!!.shareCode,
                        name = cat,
                        existingCategories = activeSharedBoard!!.categories
                    )
                } else {
                    viewModel.addChecklistCategory(cat)
                }
            },
            onConfirm = { chosenCategory, textNote ->
                if (isSharedMode && activeSharedBoard != null) {
                    viewModel.addSharedChecklistTextNote(
                        shareId = activeSharedBoard!!.shareCode,
                        ownerId = activeSharedBoard!!.ownerId,
                        text = textNote,
                        category = chosenCategory,
                        existingCategories = activeSharedBoard!!.categories
                    )
                } else {
                    viewModel.addChecklistTextNote(
                        text = textNote,
                        category = chosenCategory
                    )
                }
                textNoteTargetCategory = null
            }
        )
    }

    // Confirm & Categorize Picked Photos Dialog
    if (pendingPickedBase64List.isNotEmpty()) {
        ConfirmAddChecklistPhotosDialog(
            imagesBase64 = pendingPickedBase64List,
            initialCategory = pendingTargetCategory,
            allCategories = allCategoriesList,
            onDismiss = { pendingPickedBase64List = emptyList() },
            onAddNewCategory = { cat ->
                if (isSharedMode && activeSharedBoard != null) {
                    viewModel.addSharedChecklistCategory(
                        shareId = activeSharedBoard!!.shareCode,
                        name = cat,
                        existingCategories = activeSharedBoard!!.categories
                    )
                } else {
                    viewModel.addChecklistCategory(cat)
                }
            },
            onConfirm = { chosenCategory, caption ->
                if (isSharedMode && activeSharedBoard != null) {
                    viewModel.addSharedChecklistPhotos(
                        shareId = activeSharedBoard!!.shareCode,
                        ownerId = activeSharedBoard!!.ownerId,
                        imagesBase64 = pendingPickedBase64List,
                        category = chosenCategory,
                        caption = caption,
                        existingCategories = activeSharedBoard!!.categories
                    )
                } else {
                    viewModel.addChecklistPhotos(
                        imagesBase64 = pendingPickedBase64List,
                        category = chosenCategory,
                        caption = caption
                    )
                }
                pendingPickedBase64List = emptyList()
            }
        )
    }

    // Full-screen Photo Viewer / Editor Dialog
    activeDetailItem?.let { item ->
        val latestItem = allItems.firstOrNull { it.id == item.id } ?: item
        val sharedMeta = if (isSharedMode) sharedRawItems.firstOrNull { it.id == item.id } else null
        val canDeleteThisItem = if (!isSharedMode) {
            true
        } else {
            isSharedOwner || (canAddEditItems && sharedMeta?.createdByUid == currentUid)
        }
        val attributionLine = if (sharedMeta != null) {
            buildString {
                if (sharedMeta.createdByName.isNotBlank()) append("Added by ${sharedMeta.createdByName}")
                if (sharedMeta.updatedByName.isNotBlank() && sharedMeta.updatedByName != sharedMeta.createdByName) {
                    if (isNotEmpty()) append(" • ")
                    append("Updated by ${sharedMeta.updatedByName}")
                }
            }.ifBlank { null }
        } else null

        ChecklistPhotoDetailDialog(
            item = latestItem,
            allCategories = allCategoriesList,
            canToggleCheck = canMarkItems,
            canEditDetails = canAddEditItems,
            canDelete = canDeleteThisItem,
            attributionText = attributionLine,
            onDismiss = { activeDetailItem = null },
            onToggleCheck = {
                if (isSharedMode && activeSharedBoard != null && sharedMeta != null) {
                    viewModel.toggleSharedChecklistItem(activeSharedBoard!!.shareCode, sharedMeta)
                } else if (!isSharedMode) {
                    viewModel.toggleChecklistItem(latestItem)
                }
            },
            onUpdate = { updated ->
                if (isSharedMode && activeSharedBoard != null) {
                    viewModel.updateSharedChecklistItemDetails(
                        shareId = activeSharedBoard!!.shareCode,
                        itemId = updated.id,
                        category = updated.category,
                        caption = updated.caption
                    )
                } else {
                    viewModel.updateChecklistItem(updated)
                }
                activeDetailItem = updated
            },
            onDelete = {
                if (isSharedMode && activeSharedBoard != null) {
                    viewModel.deleteSharedChecklistItem(activeSharedBoard!!.shareCode, latestItem.id)
                } else {
                    viewModel.deleteChecklistItem(latestItem.id)
                }
                activeDetailItem = null
            }
        )
    }

    // Create Shareable Link Dialog
    createShareInitialScope?.let { scopeCat ->
        CreateShareLinkDialog(
            initialScopeCategory = scopeCat,
            allCategories = allCategoriesList,
            allItems = personalItems,
            onDismiss = { createShareInitialScope = null },
            onCreateShareLink = { title, scope, allowMark, allowAddEdit, isPublic ->
                createShareInitialScope = null
                viewModel.createAndShareChecklist(
                    title = title,
                    scopeCategory = scope,
                    allowMark = allowMark,
                    allowAddEdit = allowAddEdit,
                    isPublic = isPublic
                )
            }
        )
    }

    // Share Link Ready Dialog (newly created or re-opened from active board)
    val boardToShare = justCreatedShareBoard ?: shareReadyBoard
    if (boardToShare != null) {
        val itemsForShare = if (activeSharedBoard?.shareCode == boardToShare.shareCode) allItems else personalItems
        val isBoardOwner = boardToShare.ownerId == currentUid
        ShareLinkReadyDialog(
            board = boardToShare,
            items = itemsForShare,
            isOwner = isBoardOwner,
            onTogglePublic = { makePublic ->
                viewModel.setSharedChecklistPublic(boardToShare.shareCode, makePublic)
                if (shareReadyBoard?.shareCode == boardToShare.shareCode) {
                    shareReadyBoard = boardToShare.copy(isActive = makePublic)
                }
            },
            onDismiss = {
                shareReadyBoard = null
                viewModel.dismissJustCreatedShareBoard()
            }
        )
    }

    // Open Shared Link / Paste Share Code Dialog
    if (isOpenLinkDialogOpen) {
        OpenSharedLinkDialog(
            onDismiss = { isOpenLinkDialogOpen = false },
            onOpenCodeOrLink = { rawInput ->
                isOpenLinkDialogOpen = false
                viewModel.openSharedChecklistByCode(rawInput)
            }
        )
    }

    // Owner Settings Dialog for Shared Board
    if (isSharedSettingsOpen && activeSharedBoard != null && isSharedOwner) {
        SharedBoardSettingsDialog(
            board = activeSharedBoard!!,
            onDismiss = { isSharedSettingsOpen = false },
            onSave = { title, allowMark, allowAddEdit, isActive ->
                isSharedSettingsOpen = false
                viewModel.updateSharedChecklistSettings(
                    shareId = activeSharedBoard!!.shareCode,
                    title = title,
                    allowMark = allowMark,
                    allowAddEdit = allowAddEdit,
                    isActive = isActive
                )
            },
            onDeleteBoard = {
                isSharedSettingsOpen = false
                viewModel.deleteSharedChecklistBoard(activeSharedBoard!!.shareCode)
            }
        )
    }
}

@Composable
private fun ChecklistCategoryHeader(
    categoryName: String,
    totalCount: Int,
    uncheckedCount: Int,
    checkedCount: Int,
    isCollapsed: Boolean,
    canAddPhoto: Boolean,
    showShareCategory: Boolean,
    onToggleCollapse: () -> Unit,
    onShareCategory: () -> Unit,
    onEditCategory: () -> Unit,
    onAddPhotoToCategory: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggleCollapse)
            .testTag("checklist_header_${categoryName.lowercase().replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isCollapsed) Icons.Default.KeyboardArrowRight else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isCollapsed) "Expand $categoryName" else "Collapse $categoryName",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = categoryName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (totalCount > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (uncheckedCount == 0) Color(0xFF16A34A).copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (uncheckedCount == 0) "All $totalCount done ✓" else "$checkedCount/$totalCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (uncheckedCount == 0) Color(0xFF15803D) else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (canAddPhoto) {
                Spacer(modifier = Modifier.width(2.dp))
                IconButton(
                    onClick = onEditCategory,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("checklist_edit_cat_${categoryName.lowercase().replace(" ", "_")}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit or delete $categoryName category",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (showShareCategory) {
                Spacer(modifier = Modifier.width(2.dp))
                IconButton(
                    onClick = onShareCategory,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("checklist_share_cat_${categoryName.lowercase().replace(" ", "_")}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share $categoryName checklist link",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (canAddPhoto) {
                Spacer(modifier = Modifier.width(2.dp))
                IconButton(
                    onClick = onAddPhotoToCategory,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("checklist_add_to_${categoryName.lowercase().replace(" ", "_")}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add text or photo note to $categoryName",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChecklistGalleryPhotoTile(
    item: ChecklistItem,
    canToggleCheck: Boolean = true,
    onToggleCheck: () -> Unit,
    onPhotoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap: Bitmap? = remember(item.imageBase64) {
        ImageUtils.base64ToBitmap(item.imageBase64)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onPhotoClick)
            .testTag("checklist_photo_tile_${item.id}")
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = item.caption.ifBlank { "${item.category} checklist photo" },
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (item.checked) 0.55f else 1f)
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }

        // Subtle dim scrim when marked
        if (item.checked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
            )
        }

        // Top-Left Circle Toggle (48dp touch target, crisp 26dp visible circle)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(48.dp)
                .clickable(enabled = canToggleCheck, onClick = onToggleCheck)
                .testTag("checklist_circle_${item.id}"),
            contentAlignment = Alignment.TopStart
        ) {
            Box(
                modifier = Modifier
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        if (item.checked) Color(0xFF16A34A)
                        else Color.Black.copy(alpha = 0.35f)
                    )
                    .border(
                        width = 2.dp,
                        color = Color.White,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (item.checked) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Marked",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Optional Caption at Bottom
        if (item.caption.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(
                    text = item.caption,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ChecklistGalleryTextTile(
    item: ChecklistItem,
    canToggleCheck: Boolean = true,
    onToggleCheck: () -> Unit,
    onNoteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (item.checked) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val textColor = if (item.checked) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (item.checked) {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                },
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onNoteClick)
            .testTag("checklist_text_tile_${item.id}")
    ) {
        // Subtle "NOTE" icon badge top-right
        Icon(
            imageVector = Icons.Default.EditNote,
            contentDescription = "Text note",
            tint = textColor.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(7.dp)
                .size(16.dp)
        )

        // Note Body Text (padded clearly below the top-left circle)
        Text(
            text = item.caption.ifBlank { "Note" },
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = textColor,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxSize()
                .padding(start = 8.dp, end = 8.dp, top = 36.dp, bottom = 8.dp)
        )

        // Top-Left Circle Toggle (48dp touch target, crisp 26dp visible circle)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(48.dp)
                .clickable(enabled = canToggleCheck, onClick = onToggleCheck)
                .testTag("checklist_circle_${item.id}"),
            contentAlignment = Alignment.TopStart
        ) {
            Box(
                modifier = Modifier
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        if (item.checked) Color(0xFF16A34A)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    )
                    .border(
                        width = 2.dp,
                        color = if (item.checked) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (item.checked) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Marked",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyChecklistPlaceholder(
    onAddTextNote: () -> Unit,
    onAddPhotos: () -> Unit,
    onAddCategory: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FactCheck,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Your Checklist is Empty",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Add text notes or photos from your gallery, organize them into categories, and tap the top-left circle to mark items done.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAddTextNote,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("empty_checklist_add_text_btn")
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Text Note")
                }
                Button(
                    onClick = onAddPhotos,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("empty_checklist_add_photos_btn")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Photo Note")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onAddCategory,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Category")
            }
        }
    }
}

@Composable
private fun AddChecklistChoiceDialog(
    categoryName: String,
    onDismiss: () -> Unit,
    onChooseTextNote: () -> Unit,
    onChoosePhotoNote: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add to Checklist",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose what to add to \"$categoryName\":",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onChooseTextNote)
                        .testTag("btn_choose_add_text_note")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Text Note",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Write a quick checklist item, shopping list, or reminder",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onChoosePhotoNote)
                        .testTag("btn_choose_add_photo_note")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Photo Note",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Pick photos from gallery with an optional label",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AddChecklistTextNoteDialog(
    initialCategory: String,
    allCategories: List<String>,
    onDismiss: () -> Unit,
    onAddNewCategory: (String) -> Unit,
    onConfirm: (category: String, textNote: String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var noteText by remember { mutableStateOf("") }
    var showInlineCategoryInput by remember { mutableStateOf(false) }
    var newCategoryText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Add Text Note",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Checklist Text Note") },
                    placeholder = { Text("e.g. Buy 2L milk, eggs, and batteries") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_checklist_text_note"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Select Category:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allCategories.forEach { cat ->
                        val isSelected = selectedCategory.equals(cat, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 12.sp) }
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { showInlineCategoryInput = !showInlineCategoryInput },
                        label = { Text("+ New") }
                    )
                }

                AnimatedVisibility(visible = showInlineCategoryInput) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newCategoryText,
                            onValueChange = { newCategoryText = it },
                            label = { Text("New Category") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = {
                                val trimmed = newCategoryText.trim()
                                if (trimmed.isNotBlank()) {
                                    onAddNewCategory(trimmed)
                                    selectedCategory = trimmed
                                    newCategoryText = ""
                                    showInlineCategoryInput = false
                                }
                            },
                            enabled = newCategoryText.isNotBlank()
                        ) {
                            Text("Create")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = noteText.trim()
                    if (trimmed.isNotBlank()) {
                        onConfirm(selectedCategory, trimmed)
                    }
                },
                enabled = noteText.trim().isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("confirm_add_checklist_text_note")
            ) {
                Text("Save Text Note")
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
private fun AddChecklistCategoryDialog(
    onDismiss: () -> Unit,
    onAddCategory: (String) -> Unit
) {
    var categoryName by remember { mutableStateOf("") }
    val suggestions = listOf(
        "Groceries", "Packing", "Shopping", "Medicine", "Home Supplies",
        "Hardware", "Travel", "Gifts", "Pantry", "Kids"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("New Checklist Category", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        },
        text = {
            Column {
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { categoryName = it },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Groceries, Packing List") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_checklist_category_name"),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Quick suggestions:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    suggestions.forEach { s ->
                        SuggestionChip(
                            onClick = { categoryName = s },
                            label = { Text(s, fontSize = 12.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (categoryName.isNotBlank()) onAddCategory(categoryName.trim())
                },
                enabled = categoryName.isNotBlank(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Add")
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
private fun ConfirmAddChecklistPhotosDialog(
    imagesBase64: List<String>,
    initialCategory: String,
    allCategories: List<String>,
    onDismiss: () -> Unit,
    onAddNewCategory: (String) -> Unit,
    onConfirm: (category: String, caption: String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var caption by remember { mutableStateOf("") }
    var showInlineCategoryInput by remember { mutableStateOf(false) }
    var newCategoryText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (imagesBase64.size == 1) "Add Photo to Checklist" else "Add ${imagesBase64.size} Photos to Checklist",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // Thumbnail Preview Strip
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(imagesBase64) { b64 ->
                        val bmp = remember(b64) { ImageUtils.base64ToBitmap(b64) }
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Selected photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Select Category:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allCategories.forEach { cat ->
                        val isSelected = selectedCategory.equals(cat, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 12.sp) }
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { showInlineCategoryInput = !showInlineCategoryInput },
                        label = { Text("+ New") }
                    )
                }

                AnimatedVisibility(visible = showInlineCategoryInput) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newCategoryText,
                            onValueChange = { newCategoryText = it },
                            label = { Text("New Category") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = {
                                val trimmed = newCategoryText.trim()
                                if (trimmed.isNotBlank()) {
                                    onAddNewCategory(trimmed)
                                    selectedCategory = trimmed
                                    newCategoryText = ""
                                    showInlineCategoryInput = false
                                }
                            },
                            enabled = newCategoryText.isNotBlank()
                        ) {
                            Text("Create")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Label / Note (Optional)") },
                    placeholder = { Text("e.g. Whole Milk, Charger") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedCategory, caption) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("confirm_add_checklist_photos")
            ) {
                Text("Save to Checklist")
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
private fun ChecklistPhotoDetailDialog(
    item: ChecklistItem,
    allCategories: List<String>,
    canToggleCheck: Boolean = true,
    canEditDetails: Boolean = true,
    canDelete: Boolean = true,
    attributionText: String? = null,
    onDismiss: () -> Unit,
    onToggleCheck: () -> Unit,
    onUpdate: (ChecklistItem) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val isTextNote = item.isTextNote()
    val bitmap = remember(item.imageBase64) {
        if (isTextNote) null else ImageUtils.base64ToBitmap(item.imageBase64)
    }
    var captionText by remember(item.id, item.caption) { mutableStateOf(item.caption) }
    var selectedCategory by remember(item.id, item.category) { mutableStateOf(item.category.ifBlank { "General" }) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(22.dp)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (item.checked) Color(0xFF16A34A).copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = if (item.checked) "Marked Done ✓" else "Pending",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (item.checked) Color(0xFF15803D) else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = {
                                val title = item.caption.ifBlank { item.category }
                                val prefix = if (isTextNote) "📝" else "📸"
                                val textBody = "☑️ *Checklist Item (${item.category})*\n$prefix $title\nStatus: ${if (item.checked) "Marked Done ✓" else "Pending"}\n\n_Shared via HomeKeep_"
                                val imageUri = if (isTextNote) null else ImageUtils.base64ToCacheUri(
                                    context,
                                    item.imageBase64,
                                    "checklist_${System.currentTimeMillis()}.jpg"
                                )
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, textBody)
                                    if (imageUri != null) {
                                        type = "image/jpeg"
                                        putExtra(Intent.EXTRA_STREAM, imageUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    } else {
                                        type = "text/plain"
                                    }
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Checklist Note via"))
                            }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share checklist item")
                        }
                        if (canDelete) {
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete item", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                if (!attributionText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = attributionText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (!isTextNote) {
                    // Photo Preview with Top-Left Mark Circle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = item.caption,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Top-Left Circle Toggle
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .size(56.dp)
                                .clickable(enabled = canToggleCheck, onClick = onToggleCheck),
                            contentAlignment = Alignment.TopStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (item.checked) Color(0xFF16A34A)
                                        else Color.Black.copy(alpha = 0.45f)
                                    )
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.checked) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Marked",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Quick Mark / Unmark Button
                if (canToggleCheck) {
                    Button(
                        onClick = onToggleCheck,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (item.checked) MaterialTheme.colorScheme.surfaceVariant else Color(0xFF16A34A),
                            contentColor = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (item.checked) Icons.Default.RadioButtonUnchecked else Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (item.checked) "Unmark (Move back to top)" else "Mark Done (Move to bottom)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = captionText,
                    onValueChange = { if (canEditDetails) captionText = it },
                    readOnly = !canEditDetails,
                    label = { Text(if (isTextNote) "Text Note" else "Caption / Label") },
                    singleLine = !isTextNote,
                    minLines = if (isTextNote) 3 else 1,
                    maxLines = if (isTextNote) 8 else 1,
                    isError = isTextNote && captionText.trim().isBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Category:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory.equals(cat, ignoreCase = true),
                            onClick = { if (canEditDetails) selectedCategory = cat },
                            label = { Text(cat, fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val validUpdate = !isTextNote || captionText.trim().isNotBlank()
                val hasChanges = canEditDetails && validUpdate && (captionText.trim() != item.caption.trim() ||
                    !selectedCategory.equals(item.category, ignoreCase = true))

                if (hasChanges) {
                    Button(
                        onClick = {
                            onUpdate(
                                item.copy(
                                    caption = captionText.trim(),
                                    category = selectedCategory
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Changes")
                    }
                }
            }
        }
    }
}
