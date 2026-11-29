package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AreaPhoto
import com.example.data.model.ChecklistCategory
import com.example.data.model.ChecklistItem
import com.example.data.model.HouseArea
import com.example.data.model.HouseholdHabit
import com.example.data.model.HouseholdTask
import com.example.data.model.LmnWallet
import com.example.data.model.LmnWalletEntry
import com.example.data.model.SharedChecklist
import com.example.data.model.SharedChecklistItem
import com.example.data.model.UserCategoryPrefs
import com.example.data.model.WalletConfig
import com.example.data.model.WalletExpense
import com.example.data.repository.TaskRepository
import com.example.reminder.TaskReminderManager
import com.example.ui.components.ShareUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TickTickTab {
    PHOTOS, CHECKLIST, TASKS, MATRIX, WALLET, LMN_WALLET, CALENDAR
}

enum class SmartListFilter(val label: String) {
    ALL("All Chores"),
    TODAY("Today"),
    NEXT_7_DAYS("Next 7 Days"),
    HIGH_PRIORITY("High Priority"),
    COMPLETED("Completed")
}

class TaskViewModel(private val repository: TaskRepository) : ViewModel() {

    // Current Bottom Tab (defaults to TASKS on app launch as requested)
    private val _currentTab = MutableStateFlow(TickTickTab.TASKS)
    val currentTab: StateFlow<TickTickTab> = _currentTab.asStateFlow()

    // Smart List / Sidebar Selection
    private val _smartListFilter = MutableStateFlow(SmartListFilter.ALL)
    val smartListFilter: StateFlow<SmartListFilter> = _smartListFilter.asStateFlow()

    private val _selectedArea = MutableStateFlow<String?>(null) // null = all areas
    val selectedArea: StateFlow<String?> = _selectedArea.asStateFlow()

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Tasks StateFlow from Firestore
    val tasksState: StateFlow<UiState<List<HouseholdTask>>> = repository.observeTasks()
        .map<List<HouseholdTask>, UiState<List<HouseholdTask>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.message ?: "Failed to load household tasks")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    // Areas StateFlow
    val customAreasState: StateFlow<List<HouseArea>> = repository.observeAreas()
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // Habits StateFlow
    val habitsState: StateFlow<List<HouseholdHabit>> = repository.observeHabits()
        .map { list ->
            if (list.isEmpty()) HouseholdHabit.DEFAULT_HABITS else list
        }
        .catch { emit(HouseholdHabit.DEFAULT_HABITS) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = HouseholdHabit.DEFAULT_HABITS
        )

    // Photos StateFlow from Firestore
    val photosState: StateFlow<UiState<List<AreaPhoto>>> = repository.observePhotos()
        .map<List<AreaPhoto>, UiState<List<AreaPhoto>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.message ?: "Failed to load area photos")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val recycleBinPhotos: StateFlow<UiState<List<AreaPhoto>>> = repository.observeRecycleBinPhotos()
        .map<List<AreaPhoto>, UiState<List<AreaPhoto>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.message ?: "Failed to load recycle bin")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    // Checklist StateFlows from Firestore
    val checklistItemsState: StateFlow<UiState<List<ChecklistItem>>> = repository.observeChecklistItems()
        .map<List<ChecklistItem>, UiState<List<ChecklistItem>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.message ?: "Failed to load checklist photos")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val checklistCategoriesState: StateFlow<List<ChecklistCategory>> = repository.observeChecklistCategories()
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val userCategoryPrefsState: StateFlow<UserCategoryPrefs> = repository.observeUserCategoryPrefs()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UserCategoryPrefs())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserCategoryPrefs()
        )

    private val _selectedChecklistCategory = MutableStateFlow<String?>("All")
    val selectedChecklistCategory: StateFlow<String?> = _selectedChecklistCategory.asStateFlow()

    // Shared Collaborative Checklists
    val joinedSharedChecklistsState: StateFlow<List<SharedChecklist>> = repository.observeJoinedSharedChecklists()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _activeSharedChecklistId = MutableStateFlow<String?>(null)
    val activeSharedChecklistId: StateFlow<String?> = _activeSharedChecklistId.asStateFlow()

    private val _justCreatedShareBoard = MutableStateFlow<SharedChecklist?>(null)
    val justCreatedShareBoard: StateFlow<SharedChecklist?> = _justCreatedShareBoard.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeSharedChecklistBoard: StateFlow<SharedChecklist?> = _activeSharedChecklistId
        .flatMapLatest { shareId ->
            if (shareId.isNullOrBlank()) flowOf(null)
            else repository.observeSharedChecklistBoard(shareId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(null)
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeSharedChecklistItemsState: StateFlow<UiState<List<SharedChecklistItem>>> = _activeSharedChecklistId
        .flatMapLatest { shareId ->
            if (shareId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeSharedChecklistItems(shareId)
                    .map<List<SharedChecklistItem>, UiState<List<SharedChecklistItem>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        emit(UiState.Error(rootError.message ?: "Failed to load shared checklist"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(emptyList())
        )

    private val _selectedPhotoArea = MutableStateFlow<String?>("All")
    val selectedPhotoArea: StateFlow<String?> = _selectedPhotoArea.asStateFlow()

    private val _selectedPhotoCategory = MutableStateFlow<String?>("All")
    val selectedPhotoCategory: StateFlow<String?> = _selectedPhotoCategory.asStateFlow()

    val filteredPhotos: StateFlow<List<AreaPhoto>> = combine(
        photosState,
        _selectedPhotoArea,
        _selectedPhotoCategory
    ) { state, area, category ->
        if (state !is UiState.Success) return@combine emptyList()
        var all = state.data
        if (!area.isNullOrBlank() && !area.equals("All", ignoreCase = true)) {
            all = all.filter { it.area.equals(area, ignoreCase = true) }
        }
        if (!category.isNullOrBlank() && !category.equals("All", ignoreCase = true)) {
            all = all.filter { it.category.equals(category, ignoreCase = true) }
        }
        all
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    // Filtered tasks for main list
    val filteredTasks: StateFlow<List<HouseholdTask>> = combine(
        tasksState,
        _smartListFilter,
        _selectedArea,
        _selectedTag,
        _searchQuery
    ) { state, smartFilter, area, tag, query ->
        if (state !is UiState.Success) return@combine emptyList()
        var list = state.data

        // 1. House Area filter
        if (area != null && area != "All") {
            list = list.filter { it.area.equals(area, ignoreCase = true) }
        }

        // 2. Tag filter
        if (tag != null) {
            val cleanTag = tag.removePrefix("#")
            list = list.filter { it.tags.any { t -> t.removePrefix("#").equals(cleanTag, ignoreCase = true) } }
        }

        // 3. Smart List filter
        when (smartFilter) {
            SmartListFilter.ALL -> Unit
            SmartListFilter.TODAY -> {
                list = list.filter { it.dueDate.contains("Today", ignoreCase = true) || it.priority == "Urgent" }
            }
            SmartListFilter.NEXT_7_DAYS -> {
                list = list.filter { it.dueDate.isNotBlank() }
            }
            SmartListFilter.HIGH_PRIORITY -> {
                list = list.filter { it.priority == "High" || it.priority == "Urgent" }
            }
            SmartListFilter.COMPLETED -> {
                list = list.filter { it.isCompleted }
            }
        }

        // 4. Search query
        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            list = list.filter {
                it.title.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.assignedToName.lowercase().contains(q) ||
                it.area.lowercase().contains(q) ||
                it.tags.any { t -> t.lowercase().contains(q) }
            }
        }

        // Pending tasks always first; completed tasks move down to the bottom
        list.sortedBy { it.isCompleted }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    // Eisenhower Matrix groupings
    val matrixQ1UrgentImportant: StateFlow<List<HouseholdTask>> = tasksState.map { state ->
        if (state !is UiState.Success) emptyList()
        else state.data.filter { !it.isCompleted && (it.priority == "Urgent" || (it.priority == "High" && it.dueDate.contains("Today", ignoreCase = true))) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val matrixQ2NotUrgentImportant: StateFlow<List<HouseholdTask>> = tasksState.map { state ->
        if (state !is UiState.Success) emptyList()
        else state.data.filter { !it.isCompleted && (it.priority == "High" && !it.dueDate.contains("Today", ignoreCase = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val matrixQ3UrgentNotImportant: StateFlow<List<HouseholdTask>> = tasksState.map { state ->
        if (state !is UiState.Success) emptyList()
        else state.data.filter { !it.isCompleted && (it.priority == "Medium" || it.assignedToName.isNotBlank()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val matrixQ4NotUrgentNotImportant: StateFlow<List<HouseholdTask>> = tasksState.map { state ->
        if (state !is UiState.Success) emptyList()
        else state.data.filter { !it.isCompleted && it.priority == "Low" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Dialog & UI states
    private val _activeDetailTask = MutableStateFlow<HouseholdTask?>(null)
    val activeDetailTask: StateFlow<HouseholdTask?> = _activeDetailTask.asStateFlow()

    private val _taskToEdit = MutableStateFlow<HouseholdTask?>(null)
    val taskToEdit: StateFlow<HouseholdTask?> = _taskToEdit.asStateFlow()

    private val _isAddSheetOpen = MutableStateFlow(false)
    val isAddSheetOpen: StateFlow<Boolean> = _isAddSheetOpen.asStateFlow()

    private val _isManageAreasOpen = MutableStateFlow(false)
    val isManageAreasOpen: StateFlow<Boolean> = _isManageAreasOpen.asStateFlow()

    private val _areaToEdit = MutableStateFlow<HouseArea?>(null)
    val areaToEdit: StateFlow<HouseArea?> = _areaToEdit.asStateFlow()

    fun openEditArea(area: HouseArea) {
        _areaToEdit.value = area
    }

    fun closeEditArea() {
        _areaToEdit.value = null
    }

    private val _isAddHabitOpen = MutableStateFlow(false)
    val isAddHabitOpen: StateFlow<Boolean> = _isAddHabitOpen.asStateFlow()

    private val _activeAiTask = MutableStateFlow<HouseholdTask?>(null)
    val activeAiTask: StateFlow<HouseholdTask?> = _activeAiTask.asStateFlow()

    private val _activeAiPhoto = MutableStateFlow<AreaPhoto?>(null)
    val activeAiPhoto: StateFlow<AreaPhoto?> = _activeAiPhoto.asStateFlow()

    private val _taskForReminder = MutableStateFlow<HouseholdTask?>(null)
    val taskForReminder: StateFlow<HouseholdTask?> = _taskForReminder.asStateFlow()

    private val _operationMessage = MutableStateFlow<String?>(null)
    val operationMessage: StateFlow<String?> = _operationMessage.asStateFlow()

    fun openAiForTask(task: HouseholdTask) {
        _activeAiTask.value = task
    }

    fun closeAi() {
        _activeAiTask.value = null
    }

    fun openAiForPhoto(photo: AreaPhoto) {
        _activeAiPhoto.value = photo
    }

    fun closePhotoAi() {
        _activeAiPhoto.value = null
    }

    fun appendAiNotesToPhoto(photo: AreaPhoto, aiNotes: String) {
        val updatedNotes = if (photo.notes.isBlank()) {
            "💡 AI Lens Analysis:\n$aiNotes"
        } else {
            "${photo.notes}\n\n💡 AI Lens Analysis:\n$aiNotes"
        }
        viewModelScope.launch {
            try {
                repository.updatePhoto(photo.copy(notes = updatedNotes))
                _operationMessage.value = "AI findings saved to photo notes! 📝"
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = "Failed to update photo notes: ${rootCause.message ?: "Unknown error"}"
            }
        }
    }

    fun reportMessage(message: String) {
        _operationMessage.value = message
    }

    fun appendAiNotesToTask(task: HouseholdTask, aiNotes: String) {
        val updatedDescription = if (task.description.isBlank()) {
            "💡 AI Guidance:\n$aiNotes"
        } else {
            "${task.description}\n\n💡 AI Guidance:\n$aiNotes"
        }
        viewModelScope.launch {
            try {
                repository.updateTask(task.copy(description = updatedDescription))
                _operationMessage.value = "AI guidance saved to task!"
                if (_activeDetailTask.value?.id == task.id) {
                    _activeDetailTask.value = task.copy(description = updatedDescription)
                }
            } catch (e: Exception) {
                _operationMessage.value = "Failed to update task notes"
            }
        }
    }

    fun switchTab(tab: TickTickTab) {
        _currentTab.value = tab
    }

    fun selectSmartList(filter: SmartListFilter) {
        _smartListFilter.value = filter
        _selectedArea.value = null
        _selectedTag.value = null
        _currentTab.value = TickTickTab.TASKS
    }

    fun selectArea(area: String?) {
        _selectedArea.value = area
        _selectedTag.value = null
        _currentTab.value = TickTickTab.TASKS
    }

    fun openChecklistCategoryFromDrawer(category: String) {
        _activeSharedChecklistId.value = null
        _selectedChecklistCategory.value = category.ifBlank { "All" }
        _currentTab.value = TickTickTab.CHECKLIST
    }

    fun openPhotoCategoryFromDrawer(category: String) {
        _selectedPhotoCategory.value = category.ifBlank { "All" }
        _currentTab.value = TickTickTab.PHOTOS
    }

    fun selectTag(tag: String?) {
        _selectedTag.value = tag
        _selectedArea.value = null
        _currentTab.value = TickTickTab.TASKS
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openTaskDetail(task: HouseholdTask) {
        _activeDetailTask.value = task
    }

    fun closeTaskDetail() {
        _activeDetailTask.value = null
    }

    fun openAddTask(presetArea: String? = null, presetPriority: String = "Medium") {
        _taskToEdit.value = HouseholdTask(
            area = presetArea ?: _selectedArea.value ?: "Living Room",
            priority = presetPriority
        )
        _isAddSheetOpen.value = true
    }

    fun quickAddTask(title: String, area: String, priority: String, dueDate: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            try {
                repository.addTask(
                    HouseholdTask(
                        title = title.trim(),
                        area = area.ifBlank { "Living Room" },
                        priority = priority,
                        dueDate = dueDate
                    )
                )
                _operationMessage.value = "Task created in $area"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to add task: ${e.message}"
            }
        }
    }

    fun openEditTask(task: HouseholdTask) {
        _taskToEdit.value = task
        _isAddSheetOpen.value = true
    }

    fun closeAddEditSheet() {
        _isAddSheetOpen.value = false
        _taskToEdit.value = null
    }

    fun openManageAreas() {
        _isManageAreasOpen.value = true
    }

    fun closeManageAreas() {
        _isManageAreasOpen.value = false
    }

    fun openAddHabit() {
        _isAddHabitOpen.value = true
    }

    fun closeAddHabit() {
        _isAddHabitOpen.value = false
    }

    fun clearMessage() {
        _operationMessage.value = null
    }

    fun saveTask(task: HouseholdTask) {
        viewModelScope.launch {
            try {
                if (task.id.isBlank()) {
                    repository.addTask(task)
                    _operationMessage.value = "Task added to ${task.area}"
                } else {
                    repository.updateTask(task)
                    _operationMessage.value = "Task updated"
                }
                closeAddEditSheet()
                if (_activeDetailTask.value?.id == task.id) {
                    _activeDetailTask.value = task
                }
            } catch (e: Exception) {
                _operationMessage.value = "Failed: ${e.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    fun toggleTaskCompletion(task: HouseholdTask) {
        viewModelScope.launch {
            try {
                repository.toggleTaskCompletion(task)
                val newStatus = if (!task.isCompleted) "completed! 🎉" else "marked pending"
                _operationMessage.value = "'${task.title}' $newStatus"
                if (_activeDetailTask.value?.id == task.id) {
                    _activeDetailTask.value = task.copy(isCompleted = !task.isCompleted)
                }
            } catch (e: Exception) {
                _operationMessage.value = "Error updating task"
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            try {
                repository.deleteTask(taskId)
                _operationMessage.value = "Task deleted"
                closeTaskDetail()
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete task"
            }
        }
    }

    fun addArea(name: String, iconName: String, colorHex: String) {
        viewModelScope.launch {
            try {
                repository.addArea(HouseArea(name = name.trim(), iconName = iconName, colorHex = colorHex))
                _operationMessage.value = "Area '$name' added"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to add area"
            }
        }
    }

    fun updateArea(area: HouseArea, oldName: String? = null) {
        viewModelScope.launch {
            try {
                repository.updateArea(area, oldName)
                _operationMessage.value = "Area '${area.name}' updated"
                if (_selectedArea.value == oldName) {
                    _selectedArea.value = area.name
                }
                closeEditArea()
            } catch (e: Exception) {
                _operationMessage.value = "Failed to update area: ${e.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    fun deleteArea(areaId: String) {
        viewModelScope.launch {
            try {
                repository.deleteArea(areaId)
                _operationMessage.value = "Area deleted"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete area"
            }
        }
    }

    fun checkInHabit(habit: HouseholdHabit) {
        viewModelScope.launch {
            try {
                val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                repository.checkInHabit(habit, todayStr)
                _operationMessage.value = "Habit '${habit.title}' updated! 🔥"
            } catch (e: Exception) {
                _operationMessage.value = "Error updating habit"
            }
        }
    }

    fun addHabit(title: String, area: String, frequency: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            try {
                repository.addHabit(HouseholdHabit(title = title.trim(), area = area, frequency = frequency))
                _operationMessage.value = "Habit added"
                closeAddHabit()
            } catch (e: Exception) {
                _operationMessage.value = "Failed to add habit"
            }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            try {
                repository.deleteHabit(habitId)
                _operationMessage.value = "Habit removed"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to remove habit"
            }
        }
    }

    val customCategories: StateFlow<List<String>> = userCategoryPrefsState
        .map { it.customPhotoCategories }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    fun selectPhotoArea(area: String?) {
        _selectedPhotoArea.value = area ?: "All"
    }

    fun selectPhotoCategory(category: String?) {
        _selectedPhotoCategory.value = category ?: "All"
    }

    fun addCustomCategory(category: String) {
        val trimmed = category.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            try {
                repository.addCustomPhotoCategory(trimmed)
                _selectedPhotoCategory.value = trimmed
                _operationMessage.value = "Category '$trimmed' added! 🏷️"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to add photo category"
            }
        }
    }

    fun renamePhotoCategory(oldName: String, newName: String) {
        val cleanNew = newName.trim()
        if (oldName.isBlank() || cleanNew.isBlank()) return
        viewModelScope.launch {
            try {
                repository.renamePhotoCategory(oldName, cleanNew)
                if (_selectedPhotoCategory.value.equals(oldName, ignoreCase = true)) {
                    _selectedPhotoCategory.value = cleanNew
                }
                _operationMessage.value = "Category renamed to '$cleanNew'"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to rename category"
            }
        }
    }

    fun deletePhotoCategory(categoryName: String, moveToRecycleBin: Boolean) {
        if (categoryName.isBlank()) return
        viewModelScope.launch {
            try {
                repository.deletePhotoCategory(categoryName, moveToRecycleBin)
                if (_selectedPhotoCategory.value.equals(categoryName, ignoreCase = true)) {
                    _selectedPhotoCategory.value = "All"
                }
                _operationMessage.value = if (moveToRecycleBin) {
                    "Category '$categoryName' deleted (photos moved to Recycle Bin)"
                } else {
                    "Category '$categoryName' deleted (notes kept under General)"
                }
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete category"
            }
        }
    }

    fun addPhoto(
        area: String,
        caption: String,
        imageBase64: String = "",
        category: String = "General",
        notes: String = "",
        videoUrl: String = "",
        imagesBase64: List<String> = emptyList(),
        videoUrls: List<String> = emptyList()
    ) {
        val allImages = if (imagesBase64.isNotEmpty()) imagesBase64 else listOfNotNull(imageBase64.takeIf { it.isNotBlank() })
        val primary = allImages.firstOrNull() ?: imageBase64
        val allVideos = if (videoUrls.isNotEmpty()) videoUrls else listOfNotNull(videoUrl.takeIf { it.isNotBlank() })
        val primaryVideo = allVideos.firstOrNull() ?: videoUrl.trim()
        if (primary.isBlank() && primaryVideo.isBlank()) {
            _operationMessage.value = "Please select a photo before saving."
            return
        }
        viewModelScope.launch {
            try {
                repository.addPhoto(
                    AreaPhoto(
                        area = area.ifBlank { "General" },
                        caption = caption.trim(),
                        category = category.ifBlank { "General" },
                        notes = notes.trim(),
                        videoUrl = primaryVideo,
                        videoUrls = allVideos,
                        imageBase64 = primary,
                        imagesBase64 = allImages
                    )
                )
                _operationMessage.value = "Photo note saved for '${area.ifBlank { "General" }}'! 📸"
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = "Failed to save photo: ${rootCause.message ?: "Unknown error"}"
            }
        }
    }

    fun updatePhoto(
        photo: AreaPhoto,
        successMessage: String = "Photo notes & details updated! 📝"
    ) {
        viewModelScope.launch {
            try {
                repository.updatePhoto(photo)
                _operationMessage.value = successMessage
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = "Failed to update photo details: ${rootCause.message ?: "Unknown error"}"
            }
        }
    }

    fun deletePhoto(photoId: String, permanent: Boolean = false) {
        viewModelScope.launch {
            try {
                repository.deletePhoto(photoId, permanent)
                _operationMessage.value = if (permanent) "Photo note permanently deleted" else "Note moved to Recycle Bin 🗑️"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete photo"
            }
        }
    }

    fun restorePhoto(photoId: String) {
        viewModelScope.launch {
            try {
                repository.restorePhoto(photoId)
                _operationMessage.value = "Photo note restored! ♻️"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to restore photo"
            }
        }
    }

    fun restoreAllPhotos() {
        val binList = (recycleBinPhotos.value as? UiState.Success)?.data ?: emptyList()
        if (binList.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.restoreAllPhotos(binList.map { it.id })
                _operationMessage.value = "All ${binList.size} notes restored! ♻️"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to restore all notes"
            }
        }
    }

    fun permanentDeletePhoto(photoId: String) {
        viewModelScope.launch {
            try {
                repository.permanentDeletePhoto(photoId)
                _operationMessage.value = "Note permanently deleted"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to permanently delete note"
            }
        }
    }

    fun emptyRecycleBin() {
        val binList = (recycleBinPhotos.value as? UiState.Success)?.data ?: emptyList()
        if (binList.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.emptyRecycleBin(binList.map { it.id })
                _operationMessage.value = "Recycle bin emptied"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to empty recycle bin"
            }
        }
    }

    // --- Photo Checklist Actions ---

    fun selectChecklistCategory(category: String?) {
        _selectedChecklistCategory.value = category ?: "All"
    }

    fun addChecklistCategory(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            try {
                repository.addChecklistCategory(trimmed)
                _selectedChecklistCategory.value = trimmed
                _operationMessage.value = "Category '$trimmed' added to Checklist!"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to add checklist category"
            }
        }
    }

    fun deleteChecklistCategory(categoryId: String) {
        if (categoryId.isBlank()) return
        viewModelScope.launch {
            try {
                repository.deleteChecklistCategory(categoryId)
                _operationMessage.value = "Checklist category removed"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete category"
            }
        }
    }

    fun renameChecklistCategory(oldName: String, newName: String) {
        val cleanNew = newName.trim()
        if (oldName.isBlank() || cleanNew.isBlank()) return
        viewModelScope.launch {
            try {
                repository.renameChecklistCategory(oldName, cleanNew)
                if (_selectedChecklistCategory.value.equals(oldName, ignoreCase = true)) {
                    _selectedChecklistCategory.value = cleanNew
                }
                _operationMessage.value = "Category renamed to '$cleanNew'"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to rename category"
            }
        }
    }

    fun deleteChecklistCategoryByName(categoryName: String, deleteItems: Boolean) {
        if (categoryName.isBlank()) return
        viewModelScope.launch {
            try {
                repository.deleteChecklistCategoryByName(categoryName, deleteItems)
                if (_selectedChecklistCategory.value.equals(categoryName, ignoreCase = true)) {
                    _selectedChecklistCategory.value = "All"
                }
                _operationMessage.value = if (deleteItems) {
                    "Category '$categoryName' and its notes deleted"
                } else {
                    "Category '$categoryName' deleted (notes moved to General)"
                }
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete category"
            }
        }
    }

    fun addChecklistPhotos(
        imagesBase64: List<String>,
        category: String,
        caption: String = ""
    ) {
        val validImages = imagesBase64.filter { it.isNotBlank() }
        if (validImages.isEmpty()) return
        val targetCategory = category.ifBlank { "General" }
        viewModelScope.launch {
            try {
                validImages.forEach { base64 ->
                    repository.addChecklistItem(
                        ChecklistItem(
                            category = targetCategory,
                            caption = caption.trim(),
                            imageBase64 = base64,
                            checked = false,
                            checkedAtMillis = 0L
                        )
                    )
                }
                val countLabel = if (validImages.size == 1) "Photo" else "${validImages.size} photos"
                _operationMessage.value = "$countLabel added to '$targetCategory'!"
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = "Failed to save checklist photo(s): ${rootCause.message ?: "Unknown error"}"
            }
        }
    }

    fun addChecklistTextNote(
        text: String,
        category: String
    ) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return
        val targetCategory = category.ifBlank { "General" }
        viewModelScope.launch {
            try {
                repository.addChecklistItem(
                    ChecklistItem(
                        category = targetCategory,
                        caption = cleanText,
                        imageBase64 = "",
                        checked = false,
                        checkedAtMillis = 0L
                    )
                )
                _operationMessage.value = "Text note added to '$targetCategory'!"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to save text note"
            }
        }
    }

    fun toggleChecklistItem(item: ChecklistItem) {
        viewModelScope.launch {
            try {
                repository.toggleChecklistItem(item)
            } catch (e: Exception) {
                _operationMessage.value = "Failed to update checklist item"
            }
        }
    }

    fun updateChecklistItem(item: ChecklistItem) {
        viewModelScope.launch {
            try {
                repository.updateChecklistItem(item)
                _operationMessage.value = "Checklist note updated"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to update checklist note"
            }
        }
    }

    fun deleteChecklistItem(itemId: String) {
        viewModelScope.launch {
            try {
                repository.deleteChecklistItem(itemId)
                _operationMessage.value = "Removed from checklist"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete checklist photo"
            }
        }
    }

    // --- Shared Collaborative Checklist Actions ---

    private val _isCreatingShareLink = MutableStateFlow(false)
    val isCreatingShareLink: StateFlow<Boolean> = _isCreatingShareLink.asStateFlow()

    fun selectSharedChecklist(shareId: String?) {
        _activeSharedChecklistId.value = shareId
        _selectedChecklistCategory.value = "All"
    }

    fun dismissJustCreatedShareBoard() {
        _justCreatedShareBoard.value = null
    }

    fun createAndShareChecklist(
        title: String,
        scopeCategory: String,
        allowMark: Boolean,
        allowAddEdit: Boolean,
        isPublic: Boolean = true
    ) {
        viewModelScope.launch {
            _isCreatingShareLink.value = true
            try {
                val allPersonal = (checklistItemsState.value as? UiState.Success)?.data ?: emptyList()
                val itemsToCopy = if (scopeCategory.isBlank() || scopeCategory.equals("All", ignoreCase = true)) {
                    allPersonal
                } else {
                    allPersonal.filter { it.category.ifBlank { "General" }.equals(scopeCategory, ignoreCase = true) }
                }

                val customCategoryNames = checklistCategoriesState.value.map { it.name }.filter { it.isNotBlank() }
                val hiddenDefaults = userCategoryPrefsState.value.hiddenChecklistDefaults
                val visibleDefaults = ChecklistItem.DEFAULT_CATEGORIES.filterNot { def ->
                    hiddenDefaults.any { it.equals(def, ignoreCase = true) }
                }
                val categoriesToInclude = if (scopeCategory.isBlank() || scopeCategory.equals("All", ignoreCase = true)) {
                    (visibleDefaults + customCategoryNames + itemsToCopy.map { it.category })
                        .distinctBy { it.lowercase() }
                } else {
                    listOf(scopeCategory)
                }

                val createdBoard = repository.createSharedChecklist(
                    title = title,
                    scopeCategory = scopeCategory,
                    allowMark = allowMark,
                    allowAddEdit = allowAddEdit,
                    itemsToCopy = itemsToCopy,
                    categories = categoriesToInclude,
                    isPublic = isPublic
                )
                _activeSharedChecklistId.value = createdBoard.shareCode
                _selectedChecklistCategory.value = "All"
                _justCreatedShareBoard.value = createdBoard
                _operationMessage.value = if (isPublic) {
                    "Public checklist link created!"
                } else {
                    "Private checklist board created (you can make it public anytime)."
                }
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = "Failed to create shared checklist: ${rootCause.message ?: "Unknown error"}"
            } finally {
                _isCreatingShareLink.value = false
            }
        }
    }

    fun openSharedChecklistByCode(rawInput: String) {
        val extractedCode = ShareUtils.extractChecklistShareCode(rawInput)
        if (extractedCode.isNullOrBlank()) {
            _operationMessage.value = "Please enter a valid checklist link or share code"
            return
        }
        viewModelScope.launch {
            try {
                val board = repository.joinSharedChecklist(extractedCode)
                _currentTab.value = TickTickTab.CHECKLIST
                _activeSharedChecklistId.value = board.shareCode
                _selectedChecklistCategory.value = "All"
                _operationMessage.value = "Opened shared checklist: ${board.title}"
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = rootCause.message ?: "Could not open shared checklist"
            }
        }
    }

    fun updateSharedChecklistSettings(
        shareId: String,
        title: String,
        allowMark: Boolean,
        allowAddEdit: Boolean,
        isActive: Boolean
    ) {
        viewModelScope.launch {
            try {
                repository.updateSharedChecklistSettings(shareId, title, allowMark, allowAddEdit, isActive)
                _operationMessage.value = if (isActive) {
                    "Shared checklist link is now Public!"
                } else {
                    "Shared checklist link set to Private (paused)"
                }
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = "Failed to update settings: ${rootCause.message ?: "Permission denied"}"
            }
        }
    }

    fun setSharedChecklistPublic(shareId: String, isPublic: Boolean) {
        viewModelScope.launch {
            try {
                repository.setSharedChecklistPublic(shareId, isPublic)
                if (_justCreatedShareBoard.value?.shareCode == shareId) {
                    _justCreatedShareBoard.value = _justCreatedShareBoard.value?.copy(isActive = isPublic)
                }
                _operationMessage.value = if (isPublic) {
                    "Checklist link is now Public! Anyone with the link can open it."
                } else {
                    "Checklist link paused (Private)."
                }
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = "Could not update link visibility: ${rootCause.message ?: "Permission denied"}"
            }
        }
    }

    fun addSharedChecklistCategory(shareId: String, name: String, existingCategories: List<String>) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            try {
                repository.addSharedChecklistCategory(shareId, trimmed, existingCategories)
                _selectedChecklistCategory.value = trimmed
                _operationMessage.value = "Category '$trimmed' added to shared checklist!"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to add category"
            }
        }
    }

    fun renameSharedChecklistCategory(
        shareId: String,
        oldName: String,
        newName: String,
        existingCategories: List<String>
    ) {
        val cleanNew = newName.trim()
        if (oldName.isBlank() || cleanNew.isBlank()) return
        viewModelScope.launch {
            try {
                repository.renameSharedChecklistCategory(shareId, oldName, cleanNew, existingCategories)
                if (_selectedChecklistCategory.value.equals(oldName, ignoreCase = true)) {
                    _selectedChecklistCategory.value = cleanNew
                }
                _operationMessage.value = "Shared category renamed to '$cleanNew'"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to rename shared category"
            }
        }
    }

    fun deleteSharedChecklistCategory(
        shareId: String,
        categoryName: String,
        existingCategories: List<String>,
        deleteItems: Boolean
    ) {
        if (categoryName.isBlank()) return
        viewModelScope.launch {
            try {
                repository.deleteSharedChecklistCategory(shareId, categoryName, existingCategories, deleteItems)
                if (_selectedChecklistCategory.value.equals(categoryName, ignoreCase = true)) {
                    _selectedChecklistCategory.value = "All"
                }
                _operationMessage.value = if (deleteItems) {
                    "Shared category '$categoryName' deleted"
                } else {
                    "Shared category '$categoryName' removed (items moved to General)"
                }
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete shared category"
            }
        }
    }

    fun addSharedChecklistPhotos(
        shareId: String,
        ownerId: String,
        imagesBase64: List<String>,
        category: String,
        caption: String,
        existingCategories: List<String>
    ) {
        val validImages = imagesBase64.filter { it.isNotBlank() }
        if (validImages.isEmpty()) return
        val targetCategory = category.ifBlank { "General" }
        viewModelScope.launch {
            try {
                validImages.forEach { base64 ->
                    repository.addSharedChecklistItem(
                        shareId = shareId,
                        ownerId = ownerId,
                        category = targetCategory,
                        caption = caption,
                        imageBase64 = base64,
                        existingCategories = existingCategories
                    )
                }
                val countLabel = if (validImages.size == 1) "Photo" else "${validImages.size} photos"
                _operationMessage.value = "$countLabel added to shared checklist!"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to add photos: ${e.message ?: "Permission denied"}"
            }
        }
    }

    fun addSharedChecklistTextNote(
        shareId: String,
        ownerId: String,
        text: String,
        category: String,
        existingCategories: List<String>
    ) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return
        val targetCategory = category.ifBlank { "General" }
        viewModelScope.launch {
            try {
                repository.addSharedChecklistItem(
                    shareId = shareId,
                    ownerId = ownerId,
                    category = targetCategory,
                    caption = cleanText,
                    imageBase64 = "",
                    existingCategories = existingCategories
                )
                _operationMessage.value = "Text note added to shared checklist!"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to add text note: ${e.message ?: "Permission denied"}"
            }
        }
    }

    fun toggleSharedChecklistItem(shareId: String, item: SharedChecklistItem) {
        viewModelScope.launch {
            try {
                repository.toggleSharedChecklistItem(shareId, item)
            } catch (e: Exception) {
                _operationMessage.value = "You don't have permission to mark items on this checklist"
            }
        }
    }

    fun updateSharedChecklistItemDetails(
        shareId: String,
        itemId: String,
        category: String,
        caption: String
    ) {
        viewModelScope.launch {
            try {
                repository.updateSharedChecklistItemDetails(shareId, itemId, category, caption)
                _operationMessage.value = "Shared checklist item updated"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to update item"
            }
        }
    }

    fun deleteSharedChecklistItem(shareId: String, itemId: String) {
        viewModelScope.launch {
            try {
                repository.deleteSharedChecklistItem(shareId, itemId)
                _operationMessage.value = "Removed from shared checklist"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to remove item"
            }
        }
    }

    fun leaveSharedChecklist(shareId: String) {
        viewModelScope.launch {
            try {
                repository.leaveSharedChecklist(shareId)
                if (_activeSharedChecklistId.value == shareId) {
                    _activeSharedChecklistId.value = null
                    _selectedChecklistCategory.value = "All"
                }
                _operationMessage.value = "Left shared checklist"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to leave shared checklist"
            }
        }
    }

    fun deleteSharedChecklistBoard(shareId: String) {
        viewModelScope.launch {
            try {
                repository.deleteSharedChecklistBoard(shareId)
                if (_activeSharedChecklistId.value == shareId) {
                    _activeSharedChecklistId.value = null
                    _selectedChecklistCategory.value = "All"
                }
                _operationMessage.value = "Shared checklist deleted"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete shared checklist"
            }
        }
    }

    fun openScheduleReminder(task: HouseholdTask) {
        _taskForReminder.value = task
    }

    fun closeScheduleReminder() {
        _taskForReminder.value = null
    }

    fun scheduleTaskReminder(
        context: Context,
        task: HouseholdTask,
        timeMillis: Long,
        customMessage: String,
        numbers: List<String>
    ) {
        val validNumbers = numbers.filter { it.isNotBlank() }.take(4)
        val updatedTask = task.copy(
            reminderTimeMillis = timeMillis,
            reminderMessage = customMessage,
            phoneNumbers = validNumbers,
            assignedToPhone = validNumbers.firstOrNull() ?: task.assignedToPhone
        )

        viewModelScope.launch {
            try {
                repository.updateTask(updatedTask)
                TaskReminderManager.scheduleReminder(
                    context = context,
                    taskId = task.id.ifBlank { System.currentTimeMillis().toString() },
                    taskTitle = task.title,
                    area = task.area,
                    timeMillis = timeMillis,
                    phoneNumbers = validNumbers,
                    message = customMessage
                )
                _operationMessage.value = "Reminder scheduled with ${validNumbers.size} recipient(s) ⏰"
                closeScheduleReminder()
                if (_activeDetailTask.value?.id == task.id) {
                    _activeDetailTask.value = updatedTask
                }
            } catch (e: Exception) {
                _operationMessage.value = "Failed to schedule reminder: ${e.message}"
            }
        }
    }

    fun cancelTaskReminder(context: Context, task: HouseholdTask) {
        val updatedTask = task.copy(
            reminderTimeMillis = null,
            reminderMessage = ""
        )
        viewModelScope.launch {
            try {
                repository.updateTask(updatedTask)
                TaskReminderManager.cancelReminder(context, task.id)
                _operationMessage.value = "Scheduled reminder cancelled"
                closeScheduleReminder()
                if (_activeDetailTask.value?.id == task.id) {
                    _activeDetailTask.value = updatedTask
                }
            } catch (e: Exception) {
                _operationMessage.value = "Failed to cancel reminder"
            }
        }
    }

    // --- Wallet & Daily Expenses ---

    val walletExpensesState: StateFlow<UiState<List<WalletExpense>>> = repository.observeWalletExpenses()
        .map<List<WalletExpense>, UiState<List<WalletExpense>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Failed to load wallet expenses"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val walletConfigState: StateFlow<WalletConfig> = repository.observeWalletConfig()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(WalletConfig())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = WalletConfig()
        )

    private val _selectedWalletDate = MutableStateFlow(
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    )
    val selectedWalletDate: StateFlow<String> = _selectedWalletDate.asStateFlow()

    private val _selectedWalletCategory = MutableStateFlow("All")
    val selectedWalletCategory: StateFlow<String> = _selectedWalletCategory.asStateFlow()

    fun setSelectedWalletDate(dateStr: String) {
        if (dateStr.isNotBlank()) {
            _selectedWalletDate.value = dateStr
        }
    }

    fun selectWalletCategory(category: String) {
        _selectedWalletCategory.value = category.ifBlank { "All" }
    }

    fun saveWalletBalance(totalBalance: Double, currencySymbol: String) {
        viewModelScope.launch {
            try {
                repository.saveWalletBalance(totalBalance, currencySymbol)
                _operationMessage.value = "Wallet balance updated!"
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = "Failed to update balance: ${rootCause.message ?: "Unknown error"}"
            }
        }
    }

    fun saveWalletExpense(expense: WalletExpense) {
        viewModelScope.launch {
            try {
                if (expense.id.isBlank()) {
                    repository.addWalletExpense(expense)
                    _operationMessage.value = "Expense added to '${expense.category}'"
                } else {
                    repository.updateWalletExpense(expense)
                    _operationMessage.value = "Expense updated"
                }
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = "Failed to save expense: ${rootCause.message ?: "Unknown error"}"
            }
        }
    }

    fun deleteWalletExpense(expenseId: String) {
        viewModelScope.launch {
            try {
                repository.deleteWalletExpense(expenseId)
                _operationMessage.value = "Expense deleted"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete expense"
            }
        }
    }

    fun addWalletExpenseCategory(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            try {
                repository.addWalletExpenseCategory(clean)
                _operationMessage.value = "Expense category '$clean' added"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to add expense category"
            }
        }
    }

    fun renameWalletExpenseCategory(oldName: String, newName: String) {
        if (oldName.isBlank() || newName.isBlank()) return
        viewModelScope.launch {
            try {
                repository.renameWalletExpenseCategory(oldName, newName)
                if (_selectedWalletCategory.value.equals(oldName, ignoreCase = true)) {
                    _selectedWalletCategory.value = newName.trim()
                }
                _operationMessage.value = "Category renamed to '${newName.trim()}'"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to rename expense category"
            }
        }
    }

    fun deleteWalletExpenseCategory(categoryName: String, deleteExpenses: Boolean) {
        if (categoryName.isBlank()) return
        viewModelScope.launch {
            try {
                repository.deleteWalletExpenseCategory(categoryName, deleteExpenses)
                if (_selectedWalletCategory.value.equals(categoryName, ignoreCase = true)) {
                    _selectedWalletCategory.value = "All"
                }
                _operationMessage.value = if (deleteExpenses) {
                    "Category '$categoryName' and its expenses deleted"
                } else {
                    "Category '$categoryName' deleted (expenses moved to Other)"
                }
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete expense category"
            }
        }
    }

    // --- LMN Wallet (Partner Two-Way Ledger) ---

    val lmnWalletsState: StateFlow<List<LmnWallet>> = repository.observeLmnWallets()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _activeLmnWalletId = MutableStateFlow<String?>(null)
    val activeLmnWalletId: StateFlow<String?> = _activeLmnWalletId.asStateFlow()

    private val _justCreatedLmnWallet = MutableStateFlow<LmnWallet?>(null)
    val justCreatedLmnWallet: StateFlow<LmnWallet?> = _justCreatedLmnWallet.asStateFlow()

    private val _isCreatingLmnWallet = MutableStateFlow(false)
    val isCreatingLmnWallet: StateFlow<Boolean> = _isCreatingLmnWallet.asStateFlow()

    val effectiveLmnWalletId: StateFlow<String?> = combine(
        _activeLmnWalletId,
        lmnWalletsState
    ) { selectedId, wallets ->
        when {
            !selectedId.isNullOrBlank() && wallets.any { it.id == selectedId } -> selectedId
            else -> wallets.firstOrNull()?.id
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeLmnWallet: StateFlow<LmnWallet?> = effectiveLmnWalletId
        .flatMapLatest { walletId ->
            if (walletId.isNullOrBlank()) flowOf(null)
            else repository.observeLmnWallet(walletId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(null)
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeLmnWalletEntriesState: StateFlow<UiState<List<LmnWalletEntry>>> = effectiveLmnWalletId
        .flatMapLatest { walletId ->
            if (walletId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeLmnWalletEntries(walletId)
                    .map<List<LmnWalletEntry>, UiState<List<LmnWalletEntry>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        emit(UiState.Error(rootError.message ?: "Failed to load LMN Wallet entries"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(emptyList())
        )

    fun selectLmnWallet(walletId: String) {
        _activeLmnWalletId.value = walletId
    }

    fun dismissJustCreatedLmnWallet() {
        _justCreatedLmnWallet.value = null
    }

    fun createLmnWallet(
        title: String,
        ownerName: String,
        partnerName: String,
        currencySymbol: String
    ) {
        viewModelScope.launch {
            _isCreatingLmnWallet.value = true
            try {
                val created = repository.createLmnWallet(title, ownerName, partnerName, currencySymbol)
                _activeLmnWalletId.value = created.shareCode
                _justCreatedLmnWallet.value = created
                _operationMessage.value = "LMN Wallet created! Share the link with $partnerName."
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = "Failed to create LMN Wallet: ${rootCause.message ?: "Unknown error"}"
            } finally {
                _isCreatingLmnWallet.value = false
            }
        }
    }

    fun openLmnWalletByCode(rawInput: String) {
        val code = ShareUtils.extractLmnWalletShareCode(rawInput)
        if (code.isNullOrBlank()) {
            _operationMessage.value = "Please enter a valid LMN Wallet link or code"
            return
        }
        viewModelScope.launch {
            try {
                val joined = repository.joinLmnWallet(code)
                _currentTab.value = TickTickTab.LMN_WALLET
                _activeLmnWalletId.value = joined.shareCode
                _operationMessage.value = "Joined LMN Wallet: ${joined.title}"
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = rootCause.message ?: "Could not open LMN Wallet"
            }
        }
    }

    fun updateLmnWalletSettings(
        walletId: String,
        title: String,
        ownerName: String,
        partnerName: String,
        currencySymbol: String,
        linkEnabled: Boolean
    ) {
        viewModelScope.launch {
            try {
                repository.updateLmnWalletSettings(walletId, title, ownerName, partnerName, currencySymbol, linkEnabled)
                _operationMessage.value = "LMN Wallet settings updated"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to update LMN Wallet settings"
            }
        }
    }

    fun addLmnWalletEntry(
        walletId: String,
        ownerId: String,
        payerRole: String,
        amount: Double,
        note: String
    ) {
        viewModelScope.launch {
            try {
                repository.addLmnWalletEntry(walletId, ownerId, payerRole, amount, note)
            } catch (e: Exception) {
                val rootCause = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: e
                _operationMessage.value = "Failed to add entry: ${rootCause.message ?: "Permission denied"}"
            }
        }
    }

    fun updateLmnWalletEntry(
        walletId: String,
        entryId: String,
        payerRole: String,
        amount: Double,
        note: String
    ) {
        viewModelScope.launch {
            try {
                repository.updateLmnWalletEntry(walletId, entryId, payerRole, amount, note)
                _operationMessage.value = "Entry updated"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to update entry"
            }
        }
    }

    fun deleteLmnWalletEntry(walletId: String, entryId: String) {
        viewModelScope.launch {
            try {
                repository.deleteLmnWalletEntry(walletId, entryId)
                _operationMessage.value = "Entry deleted"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete entry"
            }
        }
    }

    fun leaveLmnWallet(walletId: String) {
        viewModelScope.launch {
            try {
                repository.leaveLmnWallet(walletId)
                if (_activeLmnWalletId.value == walletId) {
                    _activeLmnWalletId.value = null
                }
                _operationMessage.value = "Left shared LMN Wallet"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to leave LMN Wallet"
            }
        }
    }

    fun deleteLmnWallet(walletId: String) {
        viewModelScope.launch {
            try {
                repository.deleteLmnWallet(walletId)
                if (_activeLmnWalletId.value == walletId) {
                    _activeLmnWalletId.value = null
                }
                _operationMessage.value = "LMN Wallet deleted"
            } catch (e: Exception) {
                _operationMessage.value = "Failed to delete LMN Wallet"
            }
        }
    }

    class Factory(private val repository: TaskRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
                return TaskViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
