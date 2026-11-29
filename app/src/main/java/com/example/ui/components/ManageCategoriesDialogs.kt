package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

data class CategoryManageItem(
    val name: String,
    val itemCount: Int,
    val canDeleteWithItems: Boolean = true
)

@Composable
fun ManageCategoriesDialog(
    title: String = "Manage Categories",
    categories: List<CategoryManageItem>,
    destructiveDeleteLabel: String = "Delete Notes Too",
    onDismiss: () -> Unit,
    onAddCategory: (String) -> Unit,
    onRenameCategory: (oldName: String, newName: String) -> Unit,
    onDeleteCategory: (categoryName: String, deleteItems: Boolean) -> Unit
) {
    var newCategoryName by remember { mutableStateOf("") }
    var editingCategory by remember { mutableStateOf<CategoryManageItem?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryManageItem?>(null) }

    val cleanNew = newCategoryName.trim()
    val duplicateNew = cleanNew.isNotBlank() && categories.any { it.name.equals(cleanNew, ignoreCase = true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(24.dp))
                .testTag("manage_categories_dialog"),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Add, rename (✏️), or delete categories",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_manage_categories_dialog")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        label = { Text("New Category") },
                        placeholder = { Text("e.g. Hardware, Travel") },
                        singleLine = true,
                        isError = duplicateNew,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_manage_new_category"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (cleanNew.isNotBlank() && !duplicateNew) {
                                onAddCategory(cleanNew)
                                newCategoryName = ""
                            }
                        },
                        enabled = cleanNew.isNotBlank() && !duplicateNew,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("btn_manage_add_category")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add category")
                    }
                }

                if (duplicateNew) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Category '$cleanNew' already exists.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Categories (${categories.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (categories.isEmpty()) {
                        Text(
                            text = "No categories yet. Add one above!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        categories.forEach { catItem ->
                            val tagKey = catItem.name.lowercase().replace(" ", "_").replace("&", "and")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Category,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = catItem.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (catItem.itemCount == 0) "Empty"
                                        else if (catItem.itemCount == 1) "1 item"
                                        else "${catItem.itemCount} items",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                IconButton(
                                    onClick = { editingCategory = catItem },
                                    modifier = Modifier.testTag("edit_category_btn_$tagKey")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Rename ${catItem.name}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { deletingCategory = catItem },
                                    modifier = Modifier.testTag("delete_category_btn_$tagKey")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete ${catItem.name}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingCategory?.let { target ->
        EditCategoryDialog(
            category = target,
            existingCategories = categories.map { it.name },
            destructiveDeleteLabel = destructiveDeleteLabel,
            onDismiss = { editingCategory = null },
            onRename = { oldName, newName ->
                editingCategory = null
                onRenameCategory(oldName, newName)
            },
            onDelete = { name, deleteItems ->
                editingCategory = null
                onDeleteCategory(name, deleteItems)
            }
        )
    }

    deletingCategory?.let { target ->
        DeleteCategoryConfirmDialog(
            category = target,
            destructiveDeleteLabel = destructiveDeleteLabel,
            onDismiss = { deletingCategory = null },
            onConfirmDelete = { deleteItems ->
                val targetName = target.name
                deletingCategory = null
                onDeleteCategory(targetName, deleteItems)
            }
        )
    }
}

@Composable
fun EditCategoryDialog(
    category: CategoryManageItem,
    existingCategories: List<String>,
    destructiveDeleteLabel: String = "Delete Notes Too",
    onDismiss: () -> Unit,
    onRename: (oldName: String, newName: String) -> Unit,
    onDelete: (categoryName: String, deleteItems: Boolean) -> Unit
) {
    var nameInput by remember(category.name) { mutableStateOf(category.name) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val cleanNew = nameInput.trim().take(100)
    val collides = cleanNew.isNotBlank() &&
        !cleanNew.equals(category.name, ignoreCase = true) &&
        existingCategories.any { it.equals(cleanNew, ignoreCase = true) }
    val canSave = cleanNew.isNotBlank() && cleanNew != category.name && !collides

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Edit Category", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    isError = collides,
                    supportingText = if (collides) {
                        { Text("A category with that name already exists") }
                    } else if (category.itemCount > 0) {
                        { Text("Renaming updates all ${category.itemCount} item(s) inside") }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_edit_category_name"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_edit_category_delete")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Category", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSave) onRename(category.name, cleanNew)
                },
                enabled = canSave,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("btn_confirm_rename_category")
            ) {
                Text("Save Name")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showDeleteConfirm) {
        DeleteCategoryConfirmDialog(
            category = category,
            destructiveDeleteLabel = destructiveDeleteLabel,
            onDismiss = { showDeleteConfirm = false },
            onConfirmDelete = { deleteItems ->
                showDeleteConfirm = false
                onDelete(category.name, deleteItems)
            }
        )
    }
}

@Composable
fun DeleteCategoryConfirmDialog(
    category: CategoryManageItem,
    destructiveDeleteLabel: String = "Delete Notes Too",
    onDismiss: () -> Unit,
    onConfirmDelete: (deleteItems: Boolean) -> Unit
) {
    val isGeneral = category.name.equals("General", ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Delete '${category.name}'?",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (category.itemCount <= 0) {
                    Text(
                        text = "Remove '${category.name}' from your category list?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = "This category currently has ${category.itemCount} ${if (category.itemCount == 1) "item" else "items"}. Choose how to handle them:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!isGeneral) {
                        Button(
                            onClick = { onConfirmDelete(false) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_delete_category_move_general")
                        ) {
                            Text(
                                text = "Move ${category.itemCount} to 'General' & Delete",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (category.canDeleteWithItems) {
                        OutlinedButton(
                            onClick = { onConfirmDelete(true) },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_delete_category_with_items")
                        ) {
                            Text(
                                text = "$destructiveDeleteLabel (${category.itemCount})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (category.itemCount <= 0) {
                Button(
                    onClick = { onConfirmDelete(false) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("btn_confirm_delete_empty_category")
                ) {
                    Text("Delete")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
