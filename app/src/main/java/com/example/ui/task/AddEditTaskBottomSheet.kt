package com.example.ui.task

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.HouseArea
import com.example.data.model.HouseholdTask
import com.example.ui.components.ImageEditorDialog
import com.example.ui.components.ImageUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTaskBottomSheet(
    taskToEdit: HouseholdTask?,
    availableAreas: List<HouseArea>,
    onDismiss: () -> Unit,
    onSaveTask: (HouseholdTask) -> Unit,
    onOpenManageAreas: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var title by remember { mutableStateOf(taskToEdit?.title ?: "") }
    var description by remember { mutableStateOf(taskToEdit?.description ?: "") }
    var selectedArea by remember { mutableStateOf(taskToEdit?.area ?: availableAreas.firstOrNull()?.name ?: "Kitchen") }
    var assignedToName by remember { mutableStateOf(taskToEdit?.assignedToName ?: "") }
    val phoneNumbers = remember {
        mutableStateListOf<String>().apply {
            val existing = taskToEdit?.getAllPhoneNumbers() ?: emptyList()
            if (existing.isEmpty()) add("") else addAll(existing)
        }
    }
    var priority by remember { mutableStateOf(taskToEdit?.priority ?: "Medium") }
    var dueDate by remember { mutableStateOf(taskToEdit?.dueDate ?: "") }
    var imageBase64 by remember { mutableStateOf(taskToEdit?.imageBase64 ?: "") }
    var isProcessingImage by remember { mutableStateOf(false) }
    var isEditingImage by remember { mutableStateOf(false) }

    val selectedTags = remember {
        mutableStateListOf<String>().apply {
            addAll(taskToEdit?.tags ?: emptyList())
        }
    }
    var customTagInput by remember { mutableStateOf("") }

    val imageBitmap: Bitmap? = remember(imageBase64) {
        if (imageBase64.isNotBlank()) ImageUtils.base64ToBitmap(imageBase64) else null
    }

    // Android Zero-Permission Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessingImage = true
            coroutineScope.launch {
                val encoded = ImageUtils.uriToBase64(context, uri)
                if (encoded.isNotBlank()) {
                    imageBase64 = encoded
                }
                isProcessingImage = false
            }
        }
    }

    val predefinedPriorities = listOf("Low", "Medium", "High", "Urgent")
    val popularTags = listOf("Deep Clean", "Daily", "Weekly", "Fix It", "Groceries", "Supplies", "Yard", "Kids", "Urgent")
    val quickDueDates = listOf("Today", "Tomorrow", "This Weekend", "Next Week")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (taskToEdit?.id?.isNotBlank() == true) "Edit Household Task" else "New Household Task",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_sheet_button")
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Task Title
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task Title *") },
                placeholder = { Text("e.g. Deep clean refrigerator, Fix sink faucet") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // House Area Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "House Area / Room *",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "+ Manage Areas",
                    style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .clickable(onClick = onOpenManageAreas)
                        .padding(4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableAreas.forEach { area ->
                    FilterChip(
                        selected = selectedArea.equals(area.name, ignoreCase = true),
                        onClick = { selectedArea = area.name },
                        label = { Text(area.name) },
                        leadingIcon = if (selectedArea.equals(area.name, ignoreCase = true)) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.testTag("area_chip_${area.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Description / Instructions
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Details & Instructions") },
                placeholder = { Text("Add specific steps, materials needed, or notes...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_description_input"),
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Assignee & WhatsApp / SMS Details
            Text(
                text = "Assignee & Senders Phone List (1 to 4 numbers)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = "Add up to 4 recipient numbers to receive scheduled SMS reminders",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = assignedToName,
                onValueChange = { assignedToName = it },
                label = { Text("Assignee / Sender Name") },
                placeholder = { Text("e.g. Alex, Housekeeper, Kids") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assignee_name_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            phoneNumbers.forEachIndexed { index, phone ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { newPhone -> phoneNumbers[index] = newPhone },
                        label = { Text("Phone Number #${index + 1}") },
                        placeholder = { Text("+1 234 567 8900") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("phone_number_input_$index"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (phoneNumbers.size > 1) {
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { phoneNumbers.removeAt(index) },
                            modifier = Modifier.testTag("remove_phone_$index")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove phone number",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            if (phoneNumbers.size < 4) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { phoneNumbers.add("") },
                    modifier = Modifier.fillMaxWidth().testTag("add_phone_number_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+ Add Phone Number (${phoneNumbers.size}/4)")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Priority Selector
            Text(
                text = "Priority",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                predefinedPriorities.forEach { p ->
                    val isSelected = priority.equals(p, ignoreCase = true)
                    val pColor = when (p.lowercase()) {
                        "urgent" -> Color(0xFFD32F2F)
                        "high" -> Color(0xFFF57C00)
                        "medium" -> Color(0xFF1976D2)
                        else -> Color(0xFF388E3C)
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = { priority = p },
                        label = { Text(p) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = pColor.copy(alpha = 0.2f),
                            selectedLabelColor = pColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("priority_chip_$p")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Due Date Selector
            Text(
                text = "Due Date",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickDueDates.forEach { qDate ->
                    FilterChip(
                        selected = dueDate == qDate,
                        onClick = { dueDate = if (dueDate == qDate) "" else qDate },
                        label = { Text(qDate) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = dueDate,
                onValueChange = { dueDate = it },
                label = { Text("Custom Due Date / Time") },
                placeholder = { Text("e.g. Friday by 5 PM, Oct 31st") },
                leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("due_date_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Photo Attachment Section
            Text(
                text = "Task Photo Attachment",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (imageBitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Image(
                        bitmap = imageBitmap.asImageBitmap(),
                        contentDescription = "Attached task photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isEditingImage = true },
                        contentScale = ContentScale.Crop
                    )

                    // Edit / Crop photo overlay button on bottom-end
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clickable { isEditingImage = true }
                            .testTag("edit_crop_photo_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Crop, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Crop & Edit", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Remove image overlay button
                    IconButton(
                        onClick = { imageBase64 = "" },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remove photo",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (isEditingImage && imageBase64.isNotBlank()) {
                    ImageEditorDialog(
                        initialBase64 = imageBase64,
                        onDismiss = { isEditingImage = false },
                        onSaveImage = { editedBase64 ->
                            imageBase64 = editedBase64
                            isEditingImage = false
                        }
                    )
                }
            } else {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("add_photo_button"),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isProcessingImage
                ) {
                    if (isProcessingImage) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Compressing image...")
                    } else {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Select Photo from Gallery")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tags Section
            Text(
                text = "Tags for Easy Organization",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                popularTags.forEach { tag ->
                    val isTagSelected = selectedTags.contains(tag)
                    FilterChip(
                        selected = isTagSelected,
                        onClick = {
                            if (isTagSelected) selectedTags.remove(tag) else selectedTags.add(tag)
                        },
                        label = { Text("#$tag") }
                    )
                }

                selectedTags.filter { !popularTags.contains(it) }.forEach { customTag ->
                    FilterChip(
                        selected = true,
                        onClick = { selectedTags.remove(customTag) },
                        label = { Text("#$customTag ✕") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customTagInput,
                    onValueChange = { customTagInput = it },
                    placeholder = { Text("Add custom tag...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_tag_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val cleaned = customTagInput.trim().removePrefix("#")
                        if (cleaned.isNotBlank() && !selectedTags.contains(cleaned)) {
                            selectedTags.add(cleaned)
                            customTagInput = ""
                        }
                    },
                    modifier = Modifier.testTag("add_tag_button")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add tag")
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Save & Cancel Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        val trimmedTitle = title.trim()
                        if (trimmedTitle.isNotBlank()) {
                            val validNumbers = phoneNumbers.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(4)
                            val taskToSave = HouseholdTask(
                                id = taskToEdit?.id ?: "",
                                title = trimmedTitle,
                                description = description.trim(),
                                area = selectedArea.ifBlank { "Living Room" },
                                assignedToName = assignedToName.trim(),
                                assignedToPhone = validNumbers.firstOrNull() ?: "",
                                phoneNumbers = validNumbers,
                                reminderTimeMillis = taskToEdit?.reminderTimeMillis,
                                reminderMessage = taskToEdit?.reminderMessage ?: "",
                                priority = priority,
                                dueDate = dueDate.trim(),
                                imageBase64 = imageBase64,
                                tags = selectedTags.toList(),
                                isCompleted = taskToEdit?.isCompleted ?: false,
                                createdAt = taskToEdit?.createdAt
                            )
                            onSaveTask(taskToSave)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_task_button"),
                    enabled = title.isNotBlank() && !isProcessingImage,
                    shape = RoundedCornerShape(25.dp)
                ) {
                    Text(
                        text = if (taskToEdit?.id?.isNotBlank() == true) "Save Changes" else "Create Task",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
