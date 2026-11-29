package com.example.data.repository

import android.content.Context
import com.example.R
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
import com.example.ui.components.ImageUtils
import com.google.firebase.Firebase
import java.security.SecureRandom
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TaskRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing household tasks.")
    }

    fun observeTasks(): Flow<List<HouseholdTask>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/tasks"
        val query = db.collection("users")
            .document(uid)
            .collection("tasks")
            .orderBy("createdAt", Query.Direction.DESCENDING)

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(HouseholdTask::class.java)?.copy(
                            isCompleted = doc.getBoolean("isCompleted") ?: false
                        )
                    }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAreas(): Flow<List<HouseArea>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/areas"
        val query = db.collection("users")
            .document(uid)
            .collection("areas")
            .orderBy("createdAt", Query.Direction.ASCENDING)

        emitAll(
            query.snapshots()
                .map { snapshot -> snapshot.toObjects(HouseArea::class.java) }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeHabits(): Flow<List<HouseholdHabit>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/habits"
        val query = db.collection("users")
            .document(uid)
            .collection("habits")
            .orderBy("createdAt", Query.Direction.ASCENDING)

        emitAll(
            query.snapshots()
                .map { snapshot -> snapshot.toObjects(HouseholdHabit::class.java) }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addTask(task: HouseholdTask): String {
        val uid = requireUserId()
        val path = "users/$uid/tasks"
        val tasksRef = db.collection("users").document(uid).collection("tasks")
        val docRef = if (task.id.isNotBlank()) tasksRef.document(task.id) else tasksRef.document()

        val payload = hashMapOf<String, Any?>(
            "userId" to uid,
            "title" to task.title,
            "description" to task.description,
            "area" to task.area,
            "assignedToName" to task.assignedToName,
            "assignedToPhone" to task.assignedToPhone,
            "phoneNumbers" to task.getAllPhoneNumbers(),
            "reminderTimeMillis" to task.reminderTimeMillis,
            "reminderMessage" to task.reminderMessage,
            "priority" to task.priority,
            "isCompleted" to task.isCompleted,
            "dueDate" to task.dueDate,
            "imageBase64" to task.imageBase64,
            "tags" to task.tags,
            "subtasks" to task.subtasks,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun updateTask(task: HouseholdTask) {
        val uid = requireUserId()
        require(task.id.isNotBlank()) { "Task ID must not be blank for update" }
        val docRef = db.collection("users").document(uid).collection("tasks").document(task.id)

        val updates = hashMapOf<String, Any?>(
            "userId" to uid,
            "title" to task.title,
            "description" to task.description,
            "area" to task.area,
            "assignedToName" to task.assignedToName,
            "assignedToPhone" to task.assignedToPhone,
            "phoneNumbers" to task.getAllPhoneNumbers(),
            "reminderTimeMillis" to task.reminderTimeMillis,
            "reminderMessage" to task.reminderMessage,
            "priority" to task.priority,
            "isCompleted" to task.isCompleted,
            "dueDate" to task.dueDate,
            "imageBase64" to task.imageBase64,
            "tags" to task.tags,
            "subtasks" to task.subtasks,
            "createdAt" to (task.createdAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.set(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun toggleTaskCompletion(task: HouseholdTask) {
        updateTask(task.copy(isCompleted = !task.isCompleted))
    }

    suspend fun deleteTask(taskId: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun addArea(area: HouseArea): String {
        val uid = requireUserId()
        val areasRef = db.collection("users").document(uid).collection("areas")
        val docRef = if (area.id.isNotBlank()) areasRef.document(area.id) else areasRef.document()

        val payload = hashMapOf<String, Any?>(
            "userId" to uid,
            "name" to area.name,
            "iconName" to area.iconName,
            "colorHex" to area.colorHex,
            "createdAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun updateArea(area: HouseArea, oldName: String? = null) {
        val uid = requireUserId()
        val areasRef = db.collection("users").document(uid).collection("areas")
        val docRef = if (area.id.isNotBlank()) areasRef.document(area.id) else areasRef.document()

        val payload = hashMapOf<String, Any?>(
            "userId" to uid,
            "name" to area.name,
            "iconName" to area.iconName,
            "colorHex" to area.colorHex
        )

        try {
            docRef.set(payload, com.google.firebase.firestore.SetOptions.merge()).await()

            // If name changed, update tasks in this area
            if (!oldName.isNullOrBlank() && !oldName.equals(area.name, ignoreCase = true)) {
                val tasksToUpdate = db.collection("users").document(uid).collection("tasks")
                    .whereEqualTo("area", oldName)
                    .get().await()

                for (taskDoc in tasksToUpdate.documents) {
                    taskDoc.reference.update("area", area.name).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteArea(areaId: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("areas").document(areaId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun addHabit(habit: HouseholdHabit): String {
        val uid = requireUserId()
        val habitsRef = db.collection("users").document(uid).collection("habits")
        val docRef = if (habit.id.isNotBlank()) habitsRef.document(habit.id) else habitsRef.document()

        val payload = hashMapOf<String, Any?>(
            "userId" to uid,
            "title" to habit.title,
            "area" to habit.area,
            "frequency" to habit.frequency,
            "streak" to habit.streak,
            "lastCompletedDate" to habit.lastCompletedDate,
            "createdAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun checkInHabit(habit: HouseholdHabit, todayDate: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("habits").document(habit.id)
        val isAlreadyDoneToday = habit.lastCompletedDate == todayDate
        val newStreak = if (isAlreadyDoneToday) (habit.streak - 1).coerceAtLeast(0) else habit.streak + 1
        val newDate = if (isAlreadyDoneToday) "" else todayDate

        val updates = hashMapOf<String, Any?>(
            "userId" to uid,
            "title" to habit.title,
            "area" to habit.area,
            "frequency" to habit.frequency,
            "streak" to newStreak,
            "lastCompletedDate" to newDate,
            "createdAt" to (habit.createdAt ?: FieldValue.serverTimestamp())
        )

        try {
            docRef.set(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteHabit(habitId: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("habits").document(habitId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    fun observePhotos(): Flow<List<AreaPhoto>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/photos"
        val query = db.collection("users")
            .document(uid)
            .collection("photos")
            .orderBy("createdAt", Query.Direction.DESCENDING)

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(AreaPhoto::class.java)?.copy(
                            isDeleted = doc.getBoolean("isDeleted") ?: false
                        )
                    }.filter { !it.isDeleted }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeRecycleBinPhotos(): Flow<List<AreaPhoto>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/photos"
        val query = db.collection("users")
            .document(uid)
            .collection("photos")
            .orderBy("createdAt", Query.Direction.DESCENDING)

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(AreaPhoto::class.java)?.copy(
                            isDeleted = doc.getBoolean("isDeleted") ?: false
                        )
                    }.filter { it.isDeleted }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addPhoto(photo: AreaPhoto): String {
        val uid = requireUserId()
        val photosRef = db.collection("users").document(uid).collection("photos")
        val docRef = if (photo.id.isNotBlank()) photosRef.document(photo.id) else photosRef.document()

        val rawImages = photo.getAllImages().take(10)
        val budgetedImages = ImageUtils.recompressBase64ListForBudget(
            images = rawImages,
            totalMaxChars = 560_000,
            singleMaxChars = 350_000
        )
        val primaryImage = budgetedImages.firstOrNull()
            ?: ImageUtils.ensureMaxBase64Size(photo.getPrimaryImage(), maxBase64Chars = 350_000)
        require(primaryImage.length >= 10) {
            "Photo note must include a valid image."
        }
        val storedImages = if (budgetedImages.size > 1) budgetedImages else emptyList()
        val allVideoUrls = photo.getAllVideoUrls().map { it.trim().take(2000) }.filter { it.isNotBlank() }.distinct().take(20)
        val primaryVideoUrl = allVideoUrls.firstOrNull() ?: photo.getPrimaryVideoUrl().trim().take(2000)
        val payload = hashMapOf<String, Any?>(
            "userId" to uid,
            "area" to photo.area.trim().ifBlank { "General" }.take(100),
            "caption" to photo.caption.trim().take(2000),
            "category" to photo.category.trim().ifBlank { "General" }.take(100),
            "notes" to photo.notes.trim().take(20000),
            "videoUrl" to primaryVideoUrl,
            "videoUrls" to allVideoUrls,
            "imageBase64" to primaryImage,
            "imagesBase64" to storedImages,
            "isDeleted" to false,
            "createdAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun updatePhoto(photo: AreaPhoto) {
        val uid = requireUserId()
        require(photo.id.isNotBlank()) { "Photo ID must not be blank for update" }
        val docRef = db.collection("users").document(uid).collection("photos").document(photo.id)

        val rawImages = photo.getAllImages().take(10)
        val budgetedImages = ImageUtils.recompressBase64ListForBudget(
            images = rawImages,
            totalMaxChars = 560_000,
            singleMaxChars = 350_000
        )
        val primaryImage = budgetedImages.firstOrNull()
            ?: ImageUtils.ensureMaxBase64Size(photo.getPrimaryImage(), maxBase64Chars = 350_000)
        require(primaryImage.length >= 10) {
            "Photo note must include a valid image."
        }
        val storedImages = if (budgetedImages.size > 1) budgetedImages else emptyList()
        val allVideoUrls = photo.getAllVideoUrls().map { it.trim().take(2000) }.filter { it.isNotBlank() }.distinct().take(20)
        val primaryVideoUrl = allVideoUrls.firstOrNull() ?: photo.getPrimaryVideoUrl().trim().take(2000)
        val updates = hashMapOf<String, Any?>(
            "userId" to uid,
            "area" to photo.area.trim().ifBlank { "General" }.take(100),
            "caption" to photo.caption.trim().take(2000),
            "category" to photo.category.trim().ifBlank { "General" }.take(100),
            "notes" to photo.notes.trim().take(20000),
            "videoUrl" to primaryVideoUrl,
            "videoUrls" to allVideoUrls,
            "imageBase64" to primaryImage,
            "imagesBase64" to storedImages,
            "isDeleted" to photo.isDeleted,
            "createdAt" to (photo.createdAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (photo.deletedAt != null) {
            updates["deletedAt"] = photo.deletedAt
        }

        try {
            docRef.set(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun moveToRecycleBin(photoId: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("photos").document(photoId)
        val updates = hashMapOf<String, Any?>(
            "isDeleted" to true,
            "deletedAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.update(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun restorePhoto(photoId: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("photos").document(photoId)
        val updates = hashMapOf<String, Any?>(
            "isDeleted" to false,
            "deletedAt" to FieldValue.delete(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.update(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun restoreAllPhotos(photoIds: List<String>) {
        photoIds.forEach { id ->
            restorePhoto(id)
        }
    }

    suspend fun permanentDeletePhoto(photoId: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("photos").document(photoId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun emptyRecycleBin(photoIds: List<String>) {
        photoIds.forEach { id ->
            permanentDeletePhoto(id)
        }
    }

    suspend fun deletePhoto(photoId: String, permanent: Boolean = false) {
        if (permanent) {
            permanentDeletePhoto(photoId)
        } else {
            moveToRecycleBin(photoId)
        }
    }

    // --- Photo Checklist Items & Categories ---

    fun observeChecklistItems(): Flow<List<ChecklistItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/checklist_items"
        val query = db.collection("users")
            .document(uid)
            .collection("checklist_items")
            .orderBy("createdAt", Query.Direction.DESCENDING)

        emitAll(
            query.snapshots()
                .map { snapshot -> snapshot.toObjects(ChecklistItem::class.java) }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeChecklistCategories(): Flow<List<ChecklistCategory>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/checklist_categories"
        val query = db.collection("users")
            .document(uid)
            .collection("checklist_categories")
            .orderBy("createdAt", Query.Direction.ASCENDING)

        emitAll(
            query.snapshots()
                .map { snapshot -> snapshot.toObjects(ChecklistCategory::class.java) }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addChecklistItem(item: ChecklistItem): String {
        val uid = requireUserId()
        val cleanCaption = item.caption.trim().take(2000)
        val safeImageBase64 = ImageUtils.ensureMaxBase64Size(item.imageBase64, maxBase64Chars = 400_000)
        require(safeImageBase64.length >= 10 || cleanCaption.isNotEmpty()) {
            "Checklist note must have either text or a photo."
        }
        val itemsRef = db.collection("users").document(uid).collection("checklist_items")
        val docRef = if (item.id.isNotBlank()) itemsRef.document(item.id) else itemsRef.document()

        val payload = hashMapOf<String, Any?>(
            "userId" to uid,
            "category" to item.category.trim().ifBlank { "General" }.take(100),
            "caption" to cleanCaption,
            "imageBase64" to safeImageBase64,
            "checked" to item.checked,
            "checkedAtMillis" to item.checkedAtMillis,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun updateChecklistItem(item: ChecklistItem) {
        val uid = requireUserId()
        require(item.id.isNotBlank()) { "Checklist item ID must not be blank for update" }
        val cleanCaption = item.caption.trim().take(2000)
        val safeImageBase64 = ImageUtils.ensureMaxBase64Size(item.imageBase64, maxBase64Chars = 400_000)
        require(safeImageBase64.length >= 10 || cleanCaption.isNotEmpty()) {
            "Checklist note must have either text or a photo."
        }
        val docRef = db.collection("users").document(uid).collection("checklist_items").document(item.id)

        val updates = hashMapOf<String, Any?>(
            "userId" to uid,
            "category" to item.category.trim().ifBlank { "General" }.take(100),
            "caption" to cleanCaption,
            "imageBase64" to safeImageBase64,
            "checked" to item.checked,
            "checkedAtMillis" to item.checkedAtMillis,
            "createdAt" to (item.createdAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.set(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun toggleChecklistItem(item: ChecklistItem) {
        val newChecked = !item.checked
        val newCheckedAt = if (newChecked) System.currentTimeMillis() else 0L
        updateChecklistItem(
            item.copy(
                checked = newChecked,
                checkedAtMillis = newCheckedAt
            )
        )
    }

    suspend fun deleteChecklistItem(itemId: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("checklist_items").document(itemId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun addChecklistCategory(name: String): String {
        val uid = requireUserId()
        val cleanName = name.trim().take(100)
        require(cleanName.isNotBlank()) { "Category name cannot be blank" }
        val categoriesRef = db.collection("users").document(uid).collection("checklist_categories")
        val existingSnap = categoriesRef.get().await()
        val existingDoc = existingSnap.documents.firstOrNull {
            (it.getString("name") ?: "").trim().equals(cleanName, ignoreCase = true)
        }

        // Unhide if previously hidden default
        val userRef = db.collection("users").document(uid)
        val prefs = userRef.get().await().toObject(UserCategoryPrefs::class.java) ?: UserCategoryPrefs()
        val updatedHidden = prefs.hiddenChecklistDefaults.filterNot { it.equals(cleanName, ignoreCase = true) }
        if (updatedHidden.size != prefs.hiddenChecklistDefaults.size) {
            userRef.set(mapOf("hiddenChecklistDefaults" to updatedHidden), SetOptions.merge()).await()
        }

        if (existingDoc != null) {
            return existingDoc.id
        }

        val docRef = categoriesRef.document()
        val payload = hashMapOf<String, Any?>(
            "userId" to uid,
            "name" to cleanName,
            "createdAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteChecklistCategory(categoryId: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("checklist_categories").document(categoryId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    fun observeUserCategoryPrefs(): Flow<UserCategoryPrefs> = flow {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) snapshot.toObject(UserCategoryPrefs::class.java) ?: UserCategoryPrefs()
                    else UserCategoryPrefs()
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.GET, docRef.path)
                    throw error
                }
        )
    }

    suspend fun renameChecklistCategory(oldName: String, newName: String) {
        val uid = requireUserId()
        val cleanOld = oldName.trim()
        val cleanNew = newName.trim().take(100)
        require(cleanOld.isNotBlank() && cleanNew.isNotBlank()) { "Category name cannot be blank" }
        if (cleanOld == cleanNew) return

        val userRef = db.collection("users").document(uid)
        val categoriesRef = userRef.collection("checklist_categories")
        val itemsRef = userRef.collection("checklist_items")

        try {
            val catDocs = categoriesRef.get().await().documents
            val oldCatDocs = catDocs.filter {
                (it.getString("name") ?: "").trim().equals(cleanOld, ignoreCase = true)
            }
            val newCatExists = catDocs.any {
                (it.getString("name") ?: "").trim().equals(cleanNew, ignoreCase = true) &&
                    !cleanOld.equals(cleanNew, ignoreCase = true)
            }

            if (oldCatDocs.isNotEmpty()) {
                if (newCatExists) {
                    oldCatDocs.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                } else {
                    oldCatDocs.first().reference.update("name", cleanNew).await()
                    if (oldCatDocs.size > 1) {
                        oldCatDocs.drop(1).chunked(400).forEach { chunk ->
                            val batch = db.batch()
                            chunk.forEach { batch.delete(it.reference) }
                            batch.commit().await()
                        }
                    }
                }
            } else if (!newCatExists && ChecklistItem.DEFAULT_CATEGORIES.none { it.equals(cleanNew, ignoreCase = true) }) {
                val docRef = categoriesRef.document()
                docRef.set(
                    hashMapOf<String, Any?>(
                        "userId" to uid,
                        "name" to cleanNew,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val matchingItems = itemsRef.get().await().documents.filter { doc ->
                val cat = (doc.getString("category") ?: "General").ifBlank { "General" }
                cat.equals(cleanOld, ignoreCase = true)
            }
            matchingItems.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "category" to cleanNew,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            val prefs = userRef.get().await().toObject(UserCategoryPrefs::class.java) ?: UserCategoryPrefs()
            val updatedHidden = prefs.hiddenChecklistDefaults.toMutableList()
            val oldDefaultExact = ChecklistItem.DEFAULT_CATEGORIES.firstOrNull { it.equals(cleanOld, ignoreCase = true) }
            if (oldDefaultExact != null && !cleanOld.equals(cleanNew, ignoreCase = true)) {
                if (updatedHidden.none { it.equals(oldDefaultExact, ignoreCase = true) }) {
                    updatedHidden.add(oldDefaultExact)
                }
            }
            val filteredHidden = updatedHidden.filterNot { it.equals(cleanNew, ignoreCase = true) }
            userRef.set(mapOf("hiddenChecklistDefaults" to filteredHidden), SetOptions.merge()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, categoriesRef.path)
            throw e
        }
    }

    suspend fun deleteChecklistCategoryByName(categoryName: String, deleteItems: Boolean) {
        val uid = requireUserId()
        val cleanName = categoryName.trim()
        if (cleanName.isBlank()) return

        val userRef = db.collection("users").document(uid)
        val categoriesRef = userRef.collection("checklist_categories")
        val itemsRef = userRef.collection("checklist_items")

        try {
            val matchingCats = categoriesRef.get().await().documents.filter {
                (it.getString("name") ?: "").trim().equals(cleanName, ignoreCase = true)
            }
            matchingCats.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }

            val matchingItems = itemsRef.get().await().documents.filter { doc ->
                val cat = (doc.getString("category") ?: "General").ifBlank { "General" }
                cat.equals(cleanName, ignoreCase = true)
            }
            matchingItems.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    if (deleteItems) {
                        batch.delete(doc.reference)
                    } else {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "category" to "General",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
            }

            val prefs = userRef.get().await().toObject(UserCategoryPrefs::class.java) ?: UserCategoryPrefs()
            val updatedHidden = prefs.hiddenChecklistDefaults.toMutableList()
            val defaultExact = ChecklistItem.DEFAULT_CATEGORIES.firstOrNull { it.equals(cleanName, ignoreCase = true) }
            if (defaultExact != null && updatedHidden.none { it.equals(defaultExact, ignoreCase = true) }) {
                updatedHidden.add(defaultExact)
            }
            val finalHidden = if (!deleteItems && matchingItems.isNotEmpty()) {
                updatedHidden.filterNot { it.equals("General", ignoreCase = true) }
            } else {
                updatedHidden
            }
            userRef.set(mapOf("hiddenChecklistDefaults" to finalHidden), SetOptions.merge()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, categoriesRef.path)
            throw e
        }
    }

    suspend fun addCustomPhotoCategory(name: String) {
        val uid = requireUserId()
        val cleanName = name.trim().take(100)
        if (cleanName.isBlank()) return
        val userRef = db.collection("users").document(uid)
        try {
            val prefs = userRef.get().await().toObject(UserCategoryPrefs::class.java) ?: UserCategoryPrefs()
            val updatedCustom = (prefs.customPhotoCategories + cleanName).distinctBy { it.lowercase() }
            val updatedHidden = prefs.hiddenPhotoDefaults.filterNot { it.equals(cleanName, ignoreCase = true) }
            userRef.set(
                mapOf(
                    "customPhotoCategories" to updatedCustom,
                    "hiddenPhotoDefaults" to updatedHidden
                ),
                SetOptions.merge()
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            throw e
        }
    }

    suspend fun renamePhotoCategory(oldName: String, newName: String) {
        val uid = requireUserId()
        val cleanOld = oldName.trim()
        val cleanNew = newName.trim().take(100)
        require(cleanOld.isNotBlank() && cleanNew.isNotBlank()) { "Category name cannot be blank" }
        if (cleanOld == cleanNew) return

        val userRef = db.collection("users").document(uid)
        val photosRef = userRef.collection("photos")

        try {
            val matchingPhotos = photosRef.get().await().documents.filter { doc ->
                val isDeleted = doc.getBoolean("isDeleted") ?: false
                val cat = (doc.getString("category") ?: "General").ifBlank { "General" }
                !isDeleted && cat.equals(cleanOld, ignoreCase = true)
            }
            matchingPhotos.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "category" to cleanNew,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            val prefs = userRef.get().await().toObject(UserCategoryPrefs::class.java) ?: UserCategoryPrefs()
            val mappedCustom = prefs.customPhotoCategories
                .map { if (it.equals(cleanOld, ignoreCase = true)) cleanNew else it }
                .let { list ->
                    if (AreaPhoto.DEFAULT_CATEGORIES.any { it.equals(cleanNew, ignoreCase = true) }) list
                    else (list + cleanNew)
                }
                .distinctBy { it.lowercase() }

            val updatedHidden = prefs.hiddenPhotoDefaults.toMutableList()
            val oldDefaultExact = AreaPhoto.DEFAULT_CATEGORIES.firstOrNull { it.equals(cleanOld, ignoreCase = true) }
            if (oldDefaultExact != null && !cleanOld.equals(cleanNew, ignoreCase = true)) {
                if (updatedHidden.none { it.equals(oldDefaultExact, ignoreCase = true) }) {
                    updatedHidden.add(oldDefaultExact)
                }
            }
            val finalHidden = updatedHidden.filterNot { it.equals(cleanNew, ignoreCase = true) }

            userRef.set(
                mapOf(
                    "customPhotoCategories" to mappedCustom,
                    "hiddenPhotoDefaults" to finalHidden
                ),
                SetOptions.merge()
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, photosRef.path)
            throw e
        }
    }

    suspend fun deletePhotoCategory(categoryName: String, moveToRecycleBin: Boolean) {
        val uid = requireUserId()
        val cleanName = categoryName.trim()
        if (cleanName.isBlank()) return

        val userRef = db.collection("users").document(uid)
        val photosRef = userRef.collection("photos")

        try {
            val matchingPhotos = photosRef.get().await().documents.filter { doc ->
                val isDeleted = doc.getBoolean("isDeleted") ?: false
                val cat = (doc.getString("category") ?: "General").ifBlank { "General" }
                !isDeleted && cat.equals(cleanName, ignoreCase = true)
            }
            matchingPhotos.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    if (moveToRecycleBin) {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "isDeleted" to true,
                                "deletedAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "category" to "General",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
            }

            val prefs = userRef.get().await().toObject(UserCategoryPrefs::class.java) ?: UserCategoryPrefs()
            val updatedCustom = prefs.customPhotoCategories.filterNot { it.equals(cleanName, ignoreCase = true) }
            val updatedHidden = prefs.hiddenPhotoDefaults.toMutableList()
            val defaultExact = AreaPhoto.DEFAULT_CATEGORIES.firstOrNull { it.equals(cleanName, ignoreCase = true) }
            if (defaultExact != null && updatedHidden.none { it.equals(defaultExact, ignoreCase = true) }) {
                updatedHidden.add(defaultExact)
            }
            val finalHidden = if (!moveToRecycleBin && matchingPhotos.isNotEmpty()) {
                updatedHidden.filterNot { it.equals("General", ignoreCase = true) }
            } else {
                updatedHidden
            }
            userRef.set(
                mapOf(
                    "customPhotoCategories" to updatedCustom,
                    "hiddenPhotoDefaults" to finalHidden
                ),
                SetOptions.merge()
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, photosRef.path)
            throw e
        }
    }

    // --- Shared Collaborative Checklists (Share Link & Open/Use Live) ---

    private fun currentDisplayName(): String {
        val user = auth.currentUser
        return user?.displayName?.takeIf { it.isNotBlank() }
            ?: user?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "HomeKeep User"
    }

    fun generateShareCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(10) {
            append("HK")
            repeat(8) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }

    fun observeJoinedSharedChecklists(): Flow<List<SharedChecklist>> = flow {
        val uid = requireUserId()
        val path = "shared_checklists"
        val query = db.collection("shared_checklists")
            .whereArrayContains("memberIds", uid)

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(SharedChecklist::class.java)?.copy(
                            isActive = doc.getBoolean("isActive") ?: true
                        )
                    }.sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeSharedChecklistBoard(shareId: String): Flow<SharedChecklist?> = flow {
        requireUserId()
        val docRef = db.collection("shared_checklists").document(shareId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(SharedChecklist::class.java)?.copy(
                        isActive = snapshot.getBoolean("isActive") ?: true
                    )
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.GET, docRef.path)
                    throw error
                }
        )
    }

    fun observeSharedChecklistItems(shareId: String): Flow<List<SharedChecklistItem>> = flow {
        requireUserId()
        val path = "shared_checklists/$shareId/items"
        val query = db.collection("shared_checklists")
            .document(shareId)
            .collection("items")
            .whereEqualTo("shareCode", shareId)
            .whereEqualTo("allowLinkView", true)

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SharedChecklistItem::class.java)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createSharedChecklist(
        title: String,
        scopeCategory: String,
        allowMark: Boolean,
        allowAddEdit: Boolean,
        itemsToCopy: List<ChecklistItem>,
        categories: List<String>,
        isPublic: Boolean = true
    ): SharedChecklist {
        val uid = requireUserId()
        val ownerName = currentDisplayName().take(100)
        val shareCode = generateShareCode()
        val boardRef = db.collection("shared_checklists").document(shareCode)

        val cleanTitle = title.trim().ifBlank { "Shared Checklist" }.take(120)
        val cleanScope = scopeCategory.trim().ifBlank { "All" }.take(100)
        val validItemsToCopy = itemsToCopy.filter {
            (it.imageBase64.length in 10..595_000) || (it.imageBase64.isBlank() && it.caption.trim().isNotBlank())
        }
        val normalizedCategories = (categories + validItemsToCopy.map { it.category.ifBlank { "General" } })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(50)
            .ifEmpty { listOf("General") }

        val boardPayload = hashMapOf<String, Any?>(
            "ownerId" to uid,
            "ownerName" to ownerName,
            "title" to cleanTitle,
            "shareCode" to shareCode,
            "scopeCategory" to cleanScope,
            "allowMark" to allowMark,
            "allowAddEdit" to allowAddEdit,
            "isActive" to isPublic,
            "categories" to normalizedCategories,
            "memberIds" to listOf(uid),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            boardRef.set(boardPayload).await()

            val itemsCollection = boardRef.collection("items")
            // Commit in small byte-bounded batches (<= 5 items or <= 1.2 MB per batch) to stay well below Firestore's 10 MiB WriteBatch limit
            var currentBatch = db.batch()
            var countInBatch = 0
            var bytesInBatch = 0
            for (item in validItemsToCopy) {
                val itemDoc = itemsCollection.document()
                val itemPayload = hashMapOf<String, Any?>(
                    "shareCode" to shareCode,
                    "ownerId" to uid,
                    "createdByUid" to uid,
                    "createdByName" to ownerName,
                    "updatedByUid" to uid,
                    "updatedByName" to ownerName,
                    "category" to item.category.ifBlank { "General" }.take(100),
                    "caption" to item.caption.trim().take(2000),
                    "imageBase64" to item.imageBase64,
                    "checked" to item.checked,
                    "checkedAtMillis" to item.checkedAtMillis,
                    "allowLinkView" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                currentBatch.set(itemDoc, itemPayload)
                countInBatch++
                bytesInBatch += item.imageBase64.length + item.caption.length
                if (countInBatch >= 5 || bytesInBatch >= 1_200_000) {
                    currentBatch.commit().await()
                    currentBatch = db.batch()
                    countInBatch = 0
                    bytesInBatch = 0
                }
            }
            if (countInBatch > 0) {
                currentBatch.commit().await()
            }

            return SharedChecklist(
                id = shareCode,
                ownerId = uid,
                ownerName = ownerName,
                title = cleanTitle,
                shareCode = shareCode,
                scopeCategory = cleanScope,
                allowMark = allowMark,
                allowAddEdit = allowAddEdit,
                isActive = isPublic,
                categories = normalizedCategories,
                memberIds = listOf(uid)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, boardRef.path)
            throw e
        }
    }

    suspend fun joinSharedChecklist(shareId: String): SharedChecklist {
        val uid = requireUserId()
        val cleanId = shareId.trim()
        require(cleanId.isNotBlank()) { "Share code cannot be blank" }
        val boardRef = db.collection("shared_checklists").document(cleanId)

        try {
            val snapshot = boardRef.get().await()
            if (!snapshot.exists()) {
                throw IllegalStateException("Shared checklist '$cleanId' was not found.")
            }
            val board = snapshot.toObject(SharedChecklist::class.java)?.copy(
                isActive = snapshot.getBoolean("isActive") ?: true
            ) ?: throw IllegalStateException("Could not read shared checklist.")
            if (!board.isActive && board.ownerId != uid) {
                throw IllegalStateException("This shared checklist link is currently private/paused by the owner.")
            }
            if (uid !in board.memberIds) {
                if (board.memberIds.size >= 50) {
                    throw IllegalStateException("This shared checklist has reached the 50-member limit.")
                }
                boardRef.update(
                    mapOf(
                        "memberIds" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return board.copy(memberIds = board.memberIds + uid)
            }
            return board
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, boardRef.path)
            throw e
        }
    }

    suspend fun leaveSharedChecklist(shareId: String) {
        val uid = requireUserId()
        val boardRef = db.collection("shared_checklists").document(shareId)
        try {
            boardRef.update(
                mapOf(
                    "memberIds" to FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, boardRef.path)
            throw e
        }
    }

    suspend fun updateSharedChecklistSettings(
        shareId: String,
        title: String,
        allowMark: Boolean,
        allowAddEdit: Boolean,
        isActive: Boolean
    ) {
        requireUserId()
        val boardRef = db.collection("shared_checklists").document(shareId)
        try {
            boardRef.update(
                mapOf(
                    "title" to title.trim().ifBlank { "Shared Checklist" }.take(120),
                    "allowMark" to allowMark,
                    "allowAddEdit" to allowAddEdit,
                    "isActive" to isActive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, boardRef.path)
            throw e
        }
    }

    suspend fun setSharedChecklistPublic(shareId: String, isPublic: Boolean) {
        requireUserId()
        val boardRef = db.collection("shared_checklists").document(shareId)
        try {
            boardRef.update(
                mapOf(
                    "isActive" to isPublic,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, boardRef.path)
            throw e
        }
    }

    suspend fun addSharedChecklistCategory(
        shareId: String,
        categoryName: String,
        existingCategories: List<String>
    ) {
        requireUserId()
        val trimmed = categoryName.trim().take(100)
        if (trimmed.isBlank()) return
        if (existingCategories.any { it.equals(trimmed, ignoreCase = true) }) return
        val updatedList = (existingCategories + trimmed).take(50)
        val boardRef = db.collection("shared_checklists").document(shareId)
        try {
            boardRef.update(
                mapOf(
                    "categories" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, boardRef.path)
            throw e
        }
    }

    suspend fun renameSharedChecklistCategory(
        shareId: String,
        oldName: String,
        newName: String,
        existingCategories: List<String>
    ) {
        val uid = requireUserId()
        val displayName = currentDisplayName().take(100)
        val cleanOld = oldName.trim()
        val cleanNew = newName.trim().take(100)
        require(cleanOld.isNotBlank() && cleanNew.isNotBlank()) { "Category name cannot be blank" }
        if (cleanOld == cleanNew) return

        val boardRef = db.collection("shared_checklists").document(shareId)
        val replaced = existingCategories.map { cat ->
            if (cat.equals(cleanOld, ignoreCase = true)) cleanNew else cat
        }
        val updatedList = (if (replaced.any { it.equals(cleanNew, ignoreCase = true) }) replaced else replaced + cleanNew)
            .distinctBy { it.lowercase() }
            .take(50)
            .ifEmpty { listOf("General") }

        try {
            boardRef.update(
                mapOf(
                    "categories" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val matchingItems = boardRef.collection("items")
                .whereEqualTo("shareCode", shareId)
                .whereEqualTo("allowLinkView", true)
                .get()
                .await()
                .documents
                .filter { doc ->
                    val cat = (doc.getString("category") ?: "General").ifBlank { "General" }
                    cat.equals(cleanOld, ignoreCase = true)
                }

            matchingItems.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "category" to cleanNew,
                            "updatedByUid" to uid,
                            "updatedByName" to displayName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, boardRef.path)
            throw e
        }
    }

    suspend fun deleteSharedChecklistCategory(
        shareId: String,
        categoryName: String,
        existingCategories: List<String>,
        deleteItems: Boolean
    ) {
        val uid = requireUserId()
        val displayName = currentDisplayName().take(100)
        val cleanName = categoryName.trim()
        if (cleanName.isBlank()) return

        val boardRef = db.collection("shared_checklists").document(shareId)
        try {
            val matchingItems = boardRef.collection("items")
                .whereEqualTo("shareCode", shareId)
                .whereEqualTo("allowLinkView", true)
                .get()
                .await()
                .documents
                .filter { doc ->
                    val cat = (doc.getString("category") ?: "General").ifBlank { "General" }
                    cat.equals(cleanName, ignoreCase = true)
                }

            matchingItems.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    if (deleteItems) {
                        batch.delete(doc.reference)
                    } else {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "category" to "General",
                                "updatedByUid" to uid,
                                "updatedByName" to displayName,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
            }

            val remaining = existingCategories.filterNot { it.equals(cleanName, ignoreCase = true) }
            val updatedList = (if (!deleteItems && matchingItems.isNotEmpty() && remaining.none { it.equals("General", ignoreCase = true) }) {
                listOf("General") + remaining
            } else {
                remaining
            }).distinctBy { it.lowercase() }.take(50).ifEmpty { listOf("General") }

            boardRef.update(
                mapOf(
                    "categories" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, boardRef.path)
            throw e
        }
    }

    suspend fun addSharedChecklistItem(
        shareId: String,
        ownerId: String,
        category: String,
        caption: String,
        imageBase64: String,
        existingCategories: List<String>
    ): String {
        val uid = requireUserId()
        val displayName = currentDisplayName().take(100)
        val cleanCategory = category.trim().ifBlank { "General" }.take(100)
        val boardRef = db.collection("shared_checklists").document(shareId)
        val itemRef = boardRef.collection("items").document()

        val cleanCaption = caption.trim().take(2000)
        val safeImageBase64 = ImageUtils.ensureMaxBase64Size(imageBase64, maxBase64Chars = 400_000)
        require(safeImageBase64.length >= 10 || cleanCaption.isNotEmpty()) {
            "Shared checklist note must have either text or a photo."
        }
        val payload = hashMapOf<String, Any?>(
            "shareCode" to shareId,
            "ownerId" to ownerId,
            "createdByUid" to uid,
            "createdByName" to displayName,
            "updatedByUid" to uid,
            "updatedByName" to displayName,
            "category" to cleanCategory,
            "caption" to cleanCaption,
            "imageBase64" to safeImageBase64,
            "checked" to false,
            "checkedAtMillis" to 0L,
            "allowLinkView" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            itemRef.set(payload).await()
            if (existingCategories.none { it.equals(cleanCategory, ignoreCase = true) }) {
                addSharedChecklistCategory(shareId, cleanCategory, existingCategories)
            }
            return itemRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, itemRef.path)
            throw e
        }
    }

    suspend fun toggleSharedChecklistItem(shareId: String, item: SharedChecklistItem) {
        val uid = requireUserId()
        val displayName = currentDisplayName().take(100)
        val newChecked = !item.checked
        val newCheckedAt = if (newChecked) System.currentTimeMillis() else 0L
        val itemRef = db.collection("shared_checklists")
            .document(shareId)
            .collection("items")
            .document(item.id)

        try {
            itemRef.update(
                mapOf(
                    "checked" to newChecked,
                    "checkedAtMillis" to newCheckedAt,
                    "updatedByUid" to uid,
                    "updatedByName" to displayName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, itemRef.path)
            throw e
        }
    }

    suspend fun updateSharedChecklistItemDetails(
        shareId: String,
        itemId: String,
        category: String,
        caption: String
    ) {
        val uid = requireUserId()
        val displayName = currentDisplayName().take(100)
        val itemRef = db.collection("shared_checklists")
            .document(shareId)
            .collection("items")
            .document(itemId)

        try {
            itemRef.update(
                mapOf(
                    "category" to category.trim().ifBlank { "General" }.take(100),
                    "caption" to caption.trim().take(2000),
                    "updatedByUid" to uid,
                    "updatedByName" to displayName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, itemRef.path)
            throw e
        }
    }

    suspend fun deleteSharedChecklistItem(shareId: String, itemId: String) {
        requireUserId()
        val itemRef = db.collection("shared_checklists")
            .document(shareId)
            .collection("items")
            .document(itemId)
        try {
            itemRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, itemRef.path)
            throw e
        }
    }

    suspend fun deleteSharedChecklistBoard(shareId: String) {
        requireUserId()
        val boardRef = db.collection("shared_checklists").document(shareId)
        try {
            val itemsSnapshot = boardRef.collection("items")
                .whereEqualTo("shareCode", shareId)
                .whereEqualTo("allowLinkView", true)
                .get()
                .await()
            itemsSnapshot.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            boardRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, boardRef.path)
            throw e
        }
    }

    // --- Wallet & Daily Expenses ---

    fun observeWalletExpenses(): Flow<List<WalletExpense>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/expenses"
        val query = db.collection("users")
            .document(uid)
            .collection("expenses")
            .orderBy("expenseTimeMillis", Query.Direction.DESCENDING)

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(WalletExpense::class.java)?.copy(
                            amount = (doc.get("amount") as? Number)?.toDouble() ?: 0.0,
                            expenseTimeMillis = (doc.get("expenseTimeMillis") as? Number)?.toLong() ?: 0L
                        )
                    }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeWalletConfig(): Flow<WalletConfig> = flow {
        val uid = requireUserId()
        val docRef = db.collection("users")
            .document(uid)
            .collection("wallet_config")
            .document("main")

        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        WalletConfig(userId = uid)
                    } else {
                        snapshot.toObject(WalletConfig::class.java)?.copy(
                            totalBalance = (snapshot.get("totalBalance") as? Number)?.toDouble() ?: 0.0
                        ) ?: WalletConfig(userId = uid)
                    }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.GET, docRef.path)
                    throw error
                }
        )
    }

    suspend fun addWalletExpense(expense: WalletExpense): String {
        val uid = requireUserId()
        val expensesRef = db.collection("users").document(uid).collection("expenses")
        val docRef = if (expense.id.isNotBlank()) expensesRef.document(expense.id) else expensesRef.document()

        val cleanCategory = expense.category.trim().ifBlank { "Other" }.take(100)
        val cleanTitle = expense.title.trim().ifBlank { cleanCategory }.take(200)
        require(expense.amount > 0.0 && expense.amount <= 1_000_000_000.0) {
            "Expense amount must be greater than 0"
        }
        val cleanDate = expense.expenseDate.trim().take(20)
        require(cleanDate.length >= 8) { "Expense date is required" }

        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "title" to cleanTitle,
            "amount" to expense.amount,
            "category" to cleanCategory,
            "note" to expense.note.trim().take(1000),
            "expenseDate" to cleanDate,
            "expenseTimeMillis" to if (expense.expenseTimeMillis > 0L) expense.expenseTimeMillis else System.currentTimeMillis(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun updateWalletExpense(expense: WalletExpense) {
        val uid = requireUserId()
        require(expense.id.isNotBlank()) { "Expense ID must not be blank for update" }
        val cleanCategory = expense.category.trim().ifBlank { "Other" }.take(100)
        val cleanTitle = expense.title.trim().ifBlank { cleanCategory }.take(200)
        require(expense.amount > 0.0 && expense.amount <= 1_000_000_000.0) {
            "Expense amount must be greater than 0"
        }
        val cleanDate = expense.expenseDate.trim().take(20)
        require(cleanDate.length >= 8) { "Expense date is required" }

        val docRef = db.collection("users").document(uid).collection("expenses").document(expense.id)
        val updates = hashMapOf<String, Any>(
            "title" to cleanTitle,
            "amount" to expense.amount,
            "category" to cleanCategory,
            "note" to expense.note.trim().take(1000),
            "expenseDate" to cleanDate,
            "expenseTimeMillis" to if (expense.expenseTimeMillis > 0L) expense.expenseTimeMillis else System.currentTimeMillis(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.update(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteWalletExpense(expenseId: String) {
        val uid = requireUserId()
        require(expenseId.isNotBlank()) { "Expense ID cannot be blank" }
        val docRef = db.collection("users").document(uid).collection("expenses").document(expenseId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun saveWalletBalance(totalBalance: Double, currencySymbol: String) {
        val uid = requireUserId()
        val safeBalance = totalBalance.coerceIn(0.0, 1_000_000_000_000.0)
        val safeCurrency = currencySymbol.trim().ifBlank { "₹" }.take(10)
        val docRef = db.collection("users").document(uid).collection("wallet_config").document("main")

        try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "totalBalance" to safeBalance,
                        "currencySymbol" to safeCurrency,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "totalBalance" to safeBalance,
                        "currencySymbol" to safeCurrency,
                        "customCategories" to emptyList<String>(),
                        "hiddenDefaultCategories" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun addWalletExpenseCategory(categoryName: String) {
        val uid = requireUserId()
        val cleanName = categoryName.trim().take(100)
        if (cleanName.isBlank()) return
        val docRef = db.collection("users").document(uid).collection("wallet_config").document("main")

        try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val current = snap.toObject(WalletConfig::class.java) ?: WalletConfig(userId = uid)
                val updatedHidden = current.hiddenDefaultCategories.filterNot { it.equals(cleanName, ignoreCase = true) }
                val isDefault = WalletExpense.DEFAULT_CATEGORIES.any { it.equals(cleanName, ignoreCase = true) }
                val updatedCustom = if (isDefault || current.customCategories.any { it.equals(cleanName, ignoreCase = true) }) {
                    current.customCategories
                } else {
                    (current.customCategories + cleanName).take(50)
                }
                docRef.update(
                    mapOf(
                        "customCategories" to updatedCustom,
                        "hiddenDefaultCategories" to updatedHidden,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val isDefault = WalletExpense.DEFAULT_CATEGORIES.any { it.equals(cleanName, ignoreCase = true) }
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "totalBalance" to 0.0,
                        "currencySymbol" to "₹",
                        "customCategories" to if (isDefault) emptyList<String>() else listOf(cleanName),
                        "hiddenDefaultCategories" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun renameWalletExpenseCategory(oldName: String, newName: String) {
        val uid = requireUserId()
        val cleanOld = oldName.trim()
        val cleanNew = newName.trim().take(100)
        require(cleanOld.isNotBlank() && cleanNew.isNotBlank()) { "Category name cannot be blank" }
        if (cleanOld == cleanNew) return

        val configRef = db.collection("users").document(uid).collection("wallet_config").document("main")
        val expensesRef = db.collection("users").document(uid).collection("expenses")

        try {
            val snap = configRef.get().await()
            val current = if (snap.exists()) snap.toObject(WalletConfig::class.java) ?: WalletConfig(userId = uid) else WalletConfig(userId = uid)

            val wasDefault = WalletExpense.DEFAULT_CATEGORIES.any { it.equals(cleanOld, ignoreCase = true) }
            val newIsDefault = WalletExpense.DEFAULT_CATEGORIES.any { it.equals(cleanNew, ignoreCase = true) }

            val updatedHidden = current.hiddenDefaultCategories.toMutableList()
            if (wasDefault && updatedHidden.none { it.equals(cleanOld, ignoreCase = true) }) {
                updatedHidden.add(cleanOld)
            }
            if (newIsDefault) {
                updatedHidden.removeAll { it.equals(cleanNew, ignoreCase = true) }
            }

            val updatedCustom = current.customCategories
                .filterNot { it.equals(cleanOld, ignoreCase = true) }
                .toMutableList()
            if (!newIsDefault && updatedCustom.none { it.equals(cleanNew, ignoreCase = true) }) {
                updatedCustom.add(cleanNew)
            }

            if (snap.exists()) {
                configRef.update(
                    mapOf(
                        "customCategories" to updatedCustom.take(50),
                        "hiddenDefaultCategories" to updatedHidden.take(30),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                configRef.set(
                    mapOf(
                        "userId" to uid,
                        "totalBalance" to 0.0,
                        "currencySymbol" to "₹",
                        "customCategories" to updatedCustom.take(50),
                        "hiddenDefaultCategories" to updatedHidden.take(30),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val matchingDocs = expensesRef.get().await().documents.filter { doc ->
                val cat = (doc.getString("category") ?: "Other").ifBlank { "Other" }
                cat.equals(cleanOld, ignoreCase = true)
            }
            matchingDocs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "category" to cleanNew,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, configRef.path)
            throw e
        }
    }

    suspend fun deleteWalletExpenseCategory(categoryName: String, deleteExpenses: Boolean) {
        val uid = requireUserId()
        val cleanName = categoryName.trim()
        if (cleanName.isBlank()) return

        val configRef = db.collection("users").document(uid).collection("wallet_config").document("main")
        val expensesRef = db.collection("users").document(uid).collection("expenses")

        try {
            val snap = configRef.get().await()
            val current = if (snap.exists()) snap.toObject(WalletConfig::class.java) ?: WalletConfig(userId = uid) else WalletConfig(userId = uid)

            val isDefault = WalletExpense.DEFAULT_CATEGORIES.any { it.equals(cleanName, ignoreCase = true) }
            val updatedHidden = current.hiddenDefaultCategories.toMutableList()
            if (isDefault && updatedHidden.none { it.equals(cleanName, ignoreCase = true) }) {
                updatedHidden.add(cleanName)
            }
            val updatedCustom = current.customCategories.filterNot { it.equals(cleanName, ignoreCase = true) }

            if (snap.exists()) {
                configRef.update(
                    mapOf(
                        "customCategories" to updatedCustom.take(50),
                        "hiddenDefaultCategories" to updatedHidden.take(30),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                configRef.set(
                    mapOf(
                        "userId" to uid,
                        "totalBalance" to 0.0,
                        "currencySymbol" to "₹",
                        "customCategories" to updatedCustom.take(50),
                        "hiddenDefaultCategories" to updatedHidden.take(30),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val matchingDocs = expensesRef.get().await().documents.filter { doc ->
                val cat = (doc.getString("category") ?: "Other").ifBlank { "Other" }
                cat.equals(cleanName, ignoreCase = true)
            }
            matchingDocs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    if (deleteExpenses) {
                        batch.delete(doc.reference)
                    } else {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "category" to "Other",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, configRef.path)
            throw e
        }
    }

    // --- LMN Wallet (Partner Two-Way Ledger) ---

    private fun generateLmnShareCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        val suffix = (1..8).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        return "LMN$suffix"
    }

    fun observeLmnWallets(): Flow<List<LmnWallet>> = flow {
        val uid = requireUserId()
        val path = "lmn_wallets"
        val query = db.collection("lmn_wallets")
            .whereArrayContains("memberIds", uid)

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(LmnWallet::class.java)?.copy(
                            linkEnabled = doc.getBoolean("linkEnabled") ?: true
                        )
                    }.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeLmnWallet(walletId: String): Flow<LmnWallet?> = flow {
        requireUserId()
        val docRef = db.collection("lmn_wallets").document(walletId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(LmnWallet::class.java)?.copy(
                        linkEnabled = snapshot.getBoolean("linkEnabled") ?: true
                    )
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.GET, docRef.path)
                    throw error
                }
        )
    }

    fun observeLmnWalletEntries(walletId: String): Flow<List<LmnWalletEntry>> = flow {
        requireUserId()
        val path = "lmn_wallets/$walletId/entries"
        val query = db.collection("lmn_wallets")
            .document(walletId)
            .collection("entries")
            .whereEqualTo("walletId", walletId)
            .whereEqualTo("allowLinkView", true)

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(LmnWalletEntry::class.java)?.copy(
                            amount = (doc.get("amount") as? Number)?.toDouble() ?: 0.0,
                            entryTimeMillis = (doc.get("entryTimeMillis") as? Number)?.toLong() ?: 0L,
                            allowLinkView = doc.getBoolean("allowLinkView") ?: true
                        )
                    }.sortedBy {
                        if (it.entryTimeMillis > 0L) it.entryTimeMillis
                        else (it.createdAt?.seconds ?: 0L) * 1000L
                    }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createLmnWallet(
        title: String,
        ownerName: String,
        partnerName: String,
        currencySymbol: String
    ): LmnWallet {
        val uid = requireUserId()
        val cleanOwnerName = ownerName.trim().ifBlank { currentDisplayName() }.take(100)
        val cleanPartnerName = partnerName.trim().ifBlank { "Wife" }.take(100)
        val cleanTitle = title.trim().ifBlank { "LMN Wallet" }.take(120)
        val cleanCurrency = currencySymbol.trim().ifBlank { "₹" }.take(10)
        val shareCode = generateLmnShareCode()
        val walletRef = db.collection("lmn_wallets").document(shareCode)

        val payload = hashMapOf<String, Any>(
            "ownerId" to uid,
            "ownerName" to cleanOwnerName,
            "partnerId" to "",
            "partnerName" to cleanPartnerName,
            "title" to cleanTitle,
            "shareCode" to shareCode,
            "currencySymbol" to cleanCurrency,
            "linkEnabled" to true,
            "memberIds" to listOf(uid),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            walletRef.set(payload).await()
            return LmnWallet(
                id = shareCode,
                ownerId = uid,
                ownerName = cleanOwnerName,
                partnerId = "",
                partnerName = cleanPartnerName,
                title = cleanTitle,
                shareCode = shareCode,
                currencySymbol = cleanCurrency,
                linkEnabled = true,
                memberIds = listOf(uid)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, walletRef.path)
            throw e
        }
    }

    suspend fun joinLmnWallet(shareCode: String): LmnWallet {
        val uid = requireUserId()
        val cleanId = shareCode.trim()
        require(cleanId.isNotBlank()) { "LMN Wallet code cannot be blank" }
        val walletRef = db.collection("lmn_wallets").document(cleanId)

        try {
            val snapshot = walletRef.get().await()
            if (!snapshot.exists()) {
                throw IllegalStateException("LMN Wallet '$cleanId' was not found.")
            }
            val wallet = snapshot.toObject(LmnWallet::class.java)?.copy(
                linkEnabled = snapshot.getBoolean("linkEnabled") ?: true
            ) ?: throw IllegalStateException("Could not read LMN Wallet.")

            if (!wallet.linkEnabled && wallet.ownerId != uid) {
                throw IllegalStateException("This LMN Wallet link is currently paused by the owner.")
            }

            if (uid !in wallet.memberIds) {
                if (wallet.memberIds.size >= 10) {
                    throw IllegalStateException("This LMN Wallet has reached the member limit.")
                }
                val newPartnerId = wallet.partnerId.ifBlank { uid }
                walletRef.update(
                    mapOf(
                        "memberIds" to FieldValue.arrayUnion(uid),
                        "partnerId" to newPartnerId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return wallet.copy(
                    memberIds = wallet.memberIds + uid,
                    partnerId = newPartnerId
                )
            }
            return wallet
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, walletRef.path)
            throw e
        }
    }

    suspend fun updateLmnWalletSettings(
        walletId: String,
        title: String,
        ownerName: String,
        partnerName: String,
        currencySymbol: String,
        linkEnabled: Boolean
    ) {
        requireUserId()
        val walletRef = db.collection("lmn_wallets").document(walletId)
        try {
            walletRef.update(
                mapOf(
                    "title" to title.trim().ifBlank { "LMN Wallet" }.take(120),
                    "ownerName" to ownerName.trim().ifBlank { "Me" }.take(100),
                    "partnerName" to partnerName.trim().ifBlank { "Wife" }.take(100),
                    "currencySymbol" to currencySymbol.trim().ifBlank { "₹" }.take(10),
                    "linkEnabled" to linkEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, walletRef.path)
            throw e
        }
    }

    suspend fun addLmnWalletEntry(
        walletId: String,
        ownerId: String,
        payerRole: String,
        amount: Double,
        note: String
    ): String {
        val uid = requireUserId()
        val displayName = currentDisplayName().take(100)
        require(amount > 0.0 && amount <= 1_000_000_000.0) { "Amount must be greater than 0" }
        val cleanRole = if (payerRole == LmnWalletEntry.ROLE_PARTNER) LmnWalletEntry.ROLE_PARTNER else LmnWalletEntry.ROLE_OWNER
        val entryRef = db.collection("lmn_wallets").document(walletId).collection("entries").document()

        val payload = hashMapOf<String, Any>(
            "walletId" to walletId,
            "ownerId" to ownerId,
            "createdByUid" to uid,
            "createdByName" to displayName,
            "payerRole" to cleanRole,
            "amount" to amount,
            "note" to note.trim().take(500),
            "entryTimeMillis" to System.currentTimeMillis(),
            "allowLinkView" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            entryRef.set(payload).await()
            return entryRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, entryRef.path)
            throw e
        }
    }

    suspend fun updateLmnWalletEntry(
        walletId: String,
        entryId: String,
        payerRole: String,
        amount: Double,
        note: String
    ) {
        requireUserId()
        require(amount > 0.0 && amount <= 1_000_000_000.0) { "Amount must be greater than 0" }
        val cleanRole = if (payerRole == LmnWalletEntry.ROLE_PARTNER) LmnWalletEntry.ROLE_PARTNER else LmnWalletEntry.ROLE_OWNER
        val entryRef = db.collection("lmn_wallets").document(walletId).collection("entries").document(entryId)
        try {
            entryRef.update(
                mapOf(
                    "payerRole" to cleanRole,
                    "amount" to amount,
                    "note" to note.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, entryRef.path)
            throw e
        }
    }

    suspend fun deleteLmnWalletEntry(walletId: String, entryId: String) {
        requireUserId()
        val entryRef = db.collection("lmn_wallets").document(walletId).collection("entries").document(entryId)
        try {
            entryRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, entryRef.path)
            throw e
        }
    }

    suspend fun leaveLmnWallet(walletId: String) {
        val uid = requireUserId()
        val walletRef = db.collection("lmn_wallets").document(walletId)
        try {
            walletRef.update(
                mapOf(
                    "memberIds" to FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, walletRef.path)
            throw e
        }
    }

    suspend fun deleteLmnWallet(walletId: String) {
        requireUserId()
        val walletRef = db.collection("lmn_wallets").document(walletId)
        try {
            val entriesSnap = walletRef.collection("entries")
                .whereEqualTo("walletId", walletId)
                .whereEqualTo("allowLinkView", true)
                .get()
                .await()
            entriesSnap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            walletRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, walletRef.path)
            throw e
        }
    }
}


