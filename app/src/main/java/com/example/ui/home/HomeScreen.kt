package com.example.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AreaPhoto
import com.example.data.model.ChecklistItem
import com.example.data.model.HouseArea
import com.example.ui.ai.GeminiUniversalAiDialog
import com.example.ui.ai.PhotoAiDialog
import com.example.ui.ai.TaskAiDialog
import com.example.ui.calendar.CalendarView
import com.example.ui.checklist.ChecklistView
import com.example.ui.components.CategoryManageItem
import com.example.ui.components.ManageCategoriesDialog
import com.example.ui.components.ShareUtils
import com.example.ui.matrix.EisenhowerMatrixView
import com.example.ui.photos.PhotosView
import com.example.ui.task.AddEditTaskBottomSheet
import com.example.ui.task.EditAreaDialog
import com.example.ui.task.ManageAreasDialog
import com.example.ui.task.ScheduleReminderDialog
import com.example.ui.task.TaskDetailDialog
import com.example.ui.wallet.LmnWalletView
import com.example.ui.wallet.WalletView
import com.example.viewmodel.SmartListFilter
import com.example.viewmodel.TickTickTab
import com.example.viewmodel.TaskViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: TaskViewModel,
    onSignOut: () -> Unit
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val smartListFilter by viewModel.smartListFilter.collectAsState()
    val selectedArea by viewModel.selectedArea.collectAsState()
    val selectedTag by viewModel.selectedTag.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    val tasksState by viewModel.tasksState.collectAsState()
    val customAreas by viewModel.customAreasState.collectAsState()
    val filteredTasks by viewModel.filteredTasks.collectAsState()
    val checklistState by viewModel.checklistItemsState.collectAsState()
    val customChecklistCategories by viewModel.checklistCategoriesState.collectAsState()
    val selectedChecklistCategory by viewModel.selectedChecklistCategory.collectAsState()
    val photosState by viewModel.photosState.collectAsState()
    val customPhotoCategories by viewModel.customCategories.collectAsState()
    val selectedPhotoCategory by viewModel.selectedPhotoCategory.collectAsState()
    val userCategoryPrefs by viewModel.userCategoryPrefsState.collectAsState()

    val activeDetailTask by viewModel.activeDetailTask.collectAsState()
    val activeAiTask by viewModel.activeAiTask.collectAsState()
    val activeAiPhoto by viewModel.activeAiPhoto.collectAsState()
    val taskToEdit by viewModel.taskToEdit.collectAsState()
    val taskForReminder by viewModel.taskForReminder.collectAsState()
    val isAddSheetOpen by viewModel.isAddSheetOpen.collectAsState()
    val isManageAreasOpen by viewModel.isManageAreasOpen.collectAsState()
    val areaToEdit by viewModel.areaToEdit.collectAsState()
    val operationMessage by viewModel.operationMessage.collectAsState()

    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showGeminiAiDialog by remember { mutableStateOf(false) }
    var isManageChecklistCategoriesFromDrawer by remember { mutableStateOf(false) }
    var isManagePhotoCategoriesFromDrawer by remember { mutableStateOf(false) }

    val allTasksList = (tasksState as? UiState.Success)?.data ?: emptyList()
    val allChecklistItems = (checklistState as? UiState.Success)?.data ?: emptyList()
    val allPhotosList = (photosState as? UiState.Success)?.data ?: emptyList()

    val drawerChecklistCategories = remember(customChecklistCategories, userCategoryPrefs, allChecklistItems) {
        val hiddenDefaults = userCategoryPrefs.hiddenChecklistDefaults
        val visibleDefaults = ChecklistItem.DEFAULT_CATEGORIES.filterNot { def ->
            hiddenDefaults.any { it.equals(def, ignoreCase = true) }
        }
        val customNames = customChecklistCategories.map { it.name }.filter { it.isNotBlank() }
        val itemCats = allChecklistItems.map { it.category }.filter { it.isNotBlank() }
        (visibleDefaults + customNames + itemCats)
            .distinctBy { it.lowercase() }
    }

    val drawerPhotoCategories = remember(customPhotoCategories, userCategoryPrefs, allPhotosList) {
        val hiddenDefaults = userCategoryPrefs.hiddenPhotoDefaults
        val visibleDefaults = AreaPhoto.DEFAULT_CATEGORIES.filterNot { def ->
            hiddenDefaults.any { it.equals(def, ignoreCase = true) }
        }
        val photoCats = allPhotosList.map { it.category }.filter { it.isNotBlank() }
        (visibleDefaults + customPhotoCategories + photoCats)
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    val allAreas = remember(customAreas) {
        val list = mutableListOf<HouseArea>()
        list.addAll(HouseArea.DEFAULT_AREAS)
        customAreas.forEach { custom ->
            if (list.none { it.name.equals(custom.name, ignoreCase = true) }) {
                list.add(custom)
            }
        }
        list
    }

    LaunchedEffect(operationMessage) {
        operationMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    // Back handling: close drawer if open, otherwise return to Tasks (root tab)
    BackHandler(enabled = drawerState.isOpen || currentTab != TickTickTab.TASKS) {
        if (drawerState.isOpen) {
            coroutineScope.launch { drawerState.close() }
        } else {
            viewModel.switchTab(TickTickTab.TASKS)
        }
    }

    // Dedicated Universal Gemini AI Assistant Dialog (Ask anything!)
    if (showGeminiAiDialog) {
        GeminiUniversalAiDialog(
            onDismiss = { showGeminiAiDialog = false }
        )
    }

    // Task AI Dialog (Gemini AI Suggestions & Internet Web Search)
    activeAiTask?.let { task ->
        TaskAiDialog(
            task = task,
            onDismiss = { viewModel.closeAi() },
            onAppendNotes = { notes -> viewModel.appendAiNotesToTask(task, notes) }
        )
    }

    // Photo AI & Lens Dialog (Multimodal Gemini, Google Lens & Web Search)
    activeAiPhoto?.let { photo ->
        PhotoAiDialog(
            photo = photo,
            onDismiss = { viewModel.closePhotoAi() },
            onAppendNotes = { notes -> viewModel.appendAiNotesToPhoto(photo, notes) }
        )
    }

    // Manage Areas Dialog
    if (isManageAreasOpen) {
        ManageAreasDialog(
            allAreas = allAreas,
            onDismiss = { viewModel.closeManageAreas() },
            onAddArea = { name, icon, color -> viewModel.addArea(name, icon, color) },
            onDeleteArea = { id -> viewModel.deleteArea(id) },
            onUpdateArea = { updated, oldName -> viewModel.updateArea(updated, oldName) }
        )
    }

    // Direct Edit Area Dialog
    areaToEdit?.let { area ->
        EditAreaDialog(
            area = area,
            onDismiss = { viewModel.closeEditArea() },
            onSave = { updated, oldName -> viewModel.updateArea(updated, oldName) },
            onDelete = { id -> viewModel.deleteArea(id) }
        )
    }

    // Manage Checklist Categories Dialog (opened from side navigation drawer)
    if (isManageChecklistCategoriesFromDrawer) {
        val manageItems = remember(drawerChecklistCategories, allChecklistItems) {
            drawerChecklistCategories.map { cat ->
                val count = allChecklistItems.count { it.category.ifBlank { "General" }.equals(cat, ignoreCase = true) }
                CategoryManageItem(name = cat, itemCount = count, canDeleteWithItems = true)
            }
        }
        ManageCategoriesDialog(
            title = "Manage Checklist Categories",
            categories = manageItems,
            destructiveDeleteLabel = "Delete Category & Notes",
            onDismiss = { isManageChecklistCategoriesFromDrawer = false },
            onAddCategory = { newCategory -> viewModel.addChecklistCategory(newCategory) },
            onRenameCategory = { oldName, newName -> viewModel.renameChecklistCategory(oldName, newName) },
            onDeleteCategory = { catName, deleteItems -> viewModel.deleteChecklistCategoryByName(catName, deleteItems) }
        )
    }

    // Manage Photo Categories Dialog (opened from side navigation drawer)
    if (isManagePhotoCategoriesFromDrawer) {
        val manageItems = remember(drawerPhotoCategories, allPhotosList) {
            drawerPhotoCategories.map { cat ->
                val count = allPhotosList.count { it.category.ifBlank { "General" }.equals(cat, ignoreCase = true) }
                CategoryManageItem(name = cat, itemCount = count, canDeleteWithItems = true)
            }
        }
        ManageCategoriesDialog(
            title = "Manage Photo Categories",
            categories = manageItems,
            destructiveDeleteLabel = "Move Photos to Recycle Bin",
            onDismiss = { isManagePhotoCategoriesFromDrawer = false },
            onAddCategory = { newCategory -> viewModel.addCustomCategory(newCategory) },
            onRenameCategory = { oldName, newName -> viewModel.renamePhotoCategory(oldName, newName) },
            onDeleteCategory = { catName, moveToBin -> viewModel.deletePhotoCategory(catName, moveToBin) }
        )
    }

    // Task Detail Dialog
    activeDetailTask?.let { task ->
        TaskDetailDialog(
            task = task,
            onDismiss = { viewModel.closeTaskDetail() },
            onEdit = {
                viewModel.closeTaskDetail()
                viewModel.openEditTask(task)
            },
            onDelete = { viewModel.deleteTask(task.id) },
            onToggleCompletion = { viewModel.toggleTaskCompletion(task) },
            onAskAi = { viewModel.openAiForTask(task) },
            onOpenScheduleReminder = { viewModel.openScheduleReminder(task) }
        )
    }

    // Schedule Reminder Dialog (1-4 phone numbers, AlarmManager, high priority SMS notification)
    taskForReminder?.let { task ->
        ScheduleReminderDialog(
            task = task,
            onDismiss = { viewModel.closeScheduleReminder() },
            onScheduleReminder = { timeMillis, numbers, message ->
                viewModel.scheduleTaskReminder(context, task, timeMillis, message, numbers)
            },
            onCancelReminder = {
                viewModel.cancelTaskReminder(context, task)
            },
            onSendSmsNow = { numbers, message ->
                ShareUtils.sendSmsToNumbers(context, numbers, message)
            }
        )
    }

    // Full Add / Edit Bottom Sheet
    if (isAddSheetOpen) {
        AddEditTaskBottomSheet(
            taskToEdit = taskToEdit,
            availableAreas = allAreas,
            onDismiss = { viewModel.closeAddEditSheet() },
            onSaveTask = { task -> viewModel.saveTask(task) },
            onOpenManageAreas = { viewModel.openManageAreas() }
        )
    }

    // TickTick Navigation Drawer + Scaffold
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                TickTickDrawerContent(
                    currentTab = currentTab,
                    currentSmartFilter = smartListFilter,
                    selectedArea = selectedArea,
                    selectedTag = selectedTag,
                    allTasks = allTasksList,
                    allAreas = allAreas,
                    checklistCategories = drawerChecklistCategories,
                    checklistItems = allChecklistItems,
                    selectedChecklistCategory = selectedChecklistCategory,
                    photoCategories = drawerPhotoCategories,
                    allPhotos = allPhotosList,
                    selectedPhotoCategory = selectedPhotoCategory,
                    onSelectSmartFilter = { filter ->
                        viewModel.selectSmartList(filter)
                        coroutineScope.launch { drawerState.close() }
                    },
                    onSelectArea = { area ->
                        viewModel.selectArea(area)
                        coroutineScope.launch { drawerState.close() }
                    },
                    onSelectTag = { tag ->
                        viewModel.selectTag(tag)
                        coroutineScope.launch { drawerState.close() }
                    },
                    onOpenManageAreas = {
                        coroutineScope.launch { drawerState.close() }
                        viewModel.openManageAreas()
                    },
                    onSelectChecklistCategory = { cat ->
                        viewModel.openChecklistCategoryFromDrawer(cat)
                        coroutineScope.launch { drawerState.close() }
                    },
                    onOpenManageChecklistCategories = {
                        coroutineScope.launch { drawerState.close() }
                        isManageChecklistCategoriesFromDrawer = true
                    },
                    onSelectPhotoCategory = { cat ->
                        viewModel.openPhotoCategoryFromDrawer(cat)
                        coroutineScope.launch { drawerState.close() }
                    },
                    onOpenManagePhotoCategories = {
                        coroutineScope.launch { drawerState.close() }
                        isManagePhotoCategoriesFromDrawer = true
                    },
                    onSignOut = onSignOut,
                    onOpenGeminiAi = {
                        coroutineScope.launch { drawerState.close() }
                        showGeminiAiDialog = true
                    }
                )
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                val headerTitle = when (currentTab) {
                    TickTickTab.PHOTOS -> "Area Photos"
                    TickTickTab.CHECKLIST -> "Checklist"
                    TickTickTab.TASKS -> {
                        when {
                            selectedArea != null -> selectedArea ?: "Area"
                            selectedTag != null -> "#$selectedTag"
                            else -> smartListFilter.label
                        }
                    }
                    TickTickTab.MATRIX -> "Eisenhower Matrix"
                    TickTickTab.WALLET -> "Wallet & Expenses"
                    TickTickTab.LMN_WALLET -> "LMN Wallet"
                    TickTickTab.CALENDAR -> "Calendar Schedule"
                }

                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { coroutineScope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("open_drawer_button")
                        ) {
                            Icon(imageVector = Icons.Default.Menu, contentDescription = "Open Sidebar")
                        }
                    },
                    actions = {
                        // Prominent Universal Gemini AI Assistant Button
                        FilledTonalButton(
                            onClick = { showGeminiAiDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .height(32.dp)
                                .padding(end = 4.dp)
                                .testTag("top_bar_ask_gemini_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ask Gemini", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        if (currentTab == TickTickTab.TASKS) {
                            IconButton(onClick = { viewModel.openAddTask(presetArea = selectedArea) }) {
                                Icon(Icons.Default.Add, contentDescription = "Add Task")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                Surface(
                    color = NavigationBarDefaults.containerColor,
                    tonalElevation = NavigationBarDefaults.Elevation
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                            .height(70.dp)
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val navItems = listOf(
                            Triple(TickTickTab.PHOTOS, "Photos", Icons.Default.PhotoLibrary) to "nav_photos",
                            Triple(TickTickTab.CHECKLIST, "Checklist", Icons.Default.FactCheck) to "nav_checklist",
                            Triple(TickTickTab.TASKS, "Tasks", Icons.Default.Checklist) to "nav_tasks",
                            Triple(TickTickTab.MATRIX, "Matrix", Icons.Default.Dashboard) to "nav_matrix",
                            Triple(TickTickTab.WALLET, "Wallet", Icons.Default.AccountBalanceWallet) to "nav_wallet",
                            Triple(TickTickTab.LMN_WALLET, "LMN\nWallet", Icons.Default.Forum) to "nav_lmn_wallet",
                            Triple(TickTickTab.CALENDAR, "Calendar", Icons.Default.CalendarMonth) to "nav_calendar"
                        )
                        navItems.forEach { (itemTriple, tag) ->
                            val (tab, label, icon) = itemTriple
                            val isSelected = currentTab == tab
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.switchTab(tab) }
                                    .padding(vertical = 4.dp)
                                    .testTag(tag),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(42.dp)
                                        .height(26.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                                            else Color.Transparent
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label.replace("\n", " "),
                                        modifier = Modifier.size(20.dp),
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = label,
                                    fontSize = if (label.contains("\n")) 9.sp else 9.5.sp,
                                    lineHeight = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = if (label.contains("\n")) 2 else 1,
                                    softWrap = label.contains("\n"),
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    TickTickTab.MATRIX -> {
                        EisenhowerMatrixView(
                            viewModel = viewModel,
                            onTaskClick = { viewModel.openTaskDetail(it) }
                        )
                    }
                    TickTickTab.WALLET -> {
                        WalletView(viewModel = viewModel)
                    }
                    TickTickTab.LMN_WALLET -> {
                        LmnWalletView(viewModel = viewModel)
                    }
                    TickTickTab.CALENDAR -> {
                        CalendarView(
                            viewModel = viewModel,
                            onTaskClick = { viewModel.openTaskDetail(it) }
                        )
                    }
                    TickTickTab.CHECKLIST -> {
                        ChecklistView(viewModel = viewModel)
                    }
                    TickTickTab.PHOTOS -> {
                        PhotosView(
                            viewModel = viewModel,
                            allAreas = allAreas
                        )
                    }
                    TickTickTab.TASKS -> {
                        TasksMainView(
                            viewModel = viewModel,
                            filteredTasks = filteredTasks,
                            allTasksList = allTasksList,
                            searchQuery = searchQuery,
                            selectedArea = selectedArea,
                            allAreas = allAreas,
                            onOpenManageAreas = { viewModel.openManageAreas() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TasksMainView(
    viewModel: TaskViewModel,
    filteredTasks: List<com.example.data.model.HouseholdTask>,
    allTasksList: List<com.example.data.model.HouseholdTask>,
    searchQuery: String,
    selectedArea: String?,
    allAreas: List<HouseArea>,
    onOpenManageAreas: () -> Unit
) {
    val totalCount = allTasksList.size
    val completedCount = allTasksList.count { it.isCompleted }
    val progressPercent = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f

    Column(modifier = Modifier.fillMaxSize()) {
        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            placeholder = { Text("Search chores, areas, or assignees...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        // Horizontal Area / List Selector Chips with Pencil Edit & "+ Add Area" Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Quick "+ Add Area" Button right at the start of the scrollbar
            FilledTonalButton(
                onClick = onOpenManageAreas,
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("top_bar_add_area_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Area", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("+ Add Area", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }

            // Quick "✏️ Edit Areas" Button in the top scrollbar
            OutlinedButton(
                onClick = onOpenManageAreas,
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("top_bar_edit_areas_btn")
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Edit Areas", modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Edit Areas", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
            }

            // "All Lists" Chip
            FilterChip(
                selected = selectedArea == null,
                onClick = { viewModel.selectArea(null) },
                label = { Text("All Lists") },
                modifier = Modifier.testTag("area_chip_all")
            )

            // Individual Area Chips with Pencil Edit button right on each chip
            allAreas.forEach { area ->
                val isSelected = selectedArea?.equals(area.name, ignoreCase = true) == true
                val parsedColor = try {
                    Color(android.graphics.Color.parseColor(area.colorHex))
                } catch (e: Exception) {
                    MaterialTheme.colorScheme.primary
                }

                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.selectArea(if (isSelected) null else area.name) },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(area.name)
                            Spacer(modifier = Modifier.width(6.dp))
                            // Pencil edit icon right on the chip for 1-tap editing / renaming!
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit ${area.name}",
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.openEditArea(area) },
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(parsedColor)
                        )
                    },
                    modifier = Modifier.testTag("area_chip_${area.name}")
                )
            }
        }

        // Progress bar overview
        if (totalCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$completedCount of $totalCount completed (${(progressPercent * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LinearProgressIndicator(
                progress = { progressPercent },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        // Tasks list
        if (filteredTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TaskAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) "No tasks match your search" else "No chores in this list!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "Use the quick add bar below to add a chore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val pendingTasks = remember(filteredTasks) { filteredTasks.filter { !it.isCompleted } }
            val completedTasks = remember(filteredTasks) { filteredTasks.filter { it.isCompleted } }
            var isCompletedExpanded by remember { mutableStateOf(true) }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(pendingTasks, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        onTaskClick = { viewModel.openTaskDetail(task) },
                        onToggleCompletion = { viewModel.toggleTaskCompletion(task) },
                        onAskAi = { viewModel.openAiForTask(task) },
                        modifier = Modifier.animateItem()
                    )
                }

                if (completedTasks.isNotEmpty()) {
                    item(key = "completed_tasks_section_header") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (pendingTasks.isNotEmpty()) 8.dp else 0.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isCompletedExpanded = !isCompletedExpanded }
                                .testTag("completed_tasks_section_header")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isCompletedExpanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = if (isCompletedExpanded) "Collapse completed tasks" else "Expand completed tasks",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Completed",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${completedTasks.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isCompletedExpanded) {
                        items(completedTasks, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                onTaskClick = { viewModel.openTaskDetail(task) },
                                onToggleCompletion = { viewModel.toggleTaskCompletion(task) },
                                onAskAi = { viewModel.openAiForTask(task) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }

        // TickTick Quick Add Input Bar
        QuickAddBar(
            availableAreas = allAreas,
            currentArea = selectedArea ?: "Living Room",
            onQuickAdd = { title, area, priority, dueDate ->
                viewModel.quickAddTask(title, area, priority, dueDate)
            },
            onOpenFullAddSheet = { viewModel.openAddTask(presetArea = selectedArea) }
        )
    }
}
