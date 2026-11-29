package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.ExitToApp
import androidx.compose.material3.Divider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AreaPhoto
import com.example.data.model.ChecklistItem
import com.example.data.model.HouseArea
import com.example.data.model.HouseholdTask
import com.example.viewmodel.SmartListFilter
import com.example.viewmodel.TickTickTab
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun TickTickDrawerContent(
    currentTab: TickTickTab = TickTickTab.TASKS,
    currentSmartFilter: SmartListFilter,
    selectedArea: String?,
    selectedTag: String?,
    allTasks: List<HouseholdTask>,
    allAreas: List<HouseArea>,
    checklistCategories: List<String> = ChecklistItem.DEFAULT_CATEGORIES,
    checklistItems: List<ChecklistItem> = emptyList(),
    selectedChecklistCategory: String? = "All",
    photoCategories: List<String> = AreaPhoto.DEFAULT_CATEGORIES,
    allPhotos: List<AreaPhoto> = emptyList(),
    selectedPhotoCategory: String? = "All",
    onSelectSmartFilter: (SmartListFilter) -> Unit,
    onSelectArea: (String?) -> Unit,
    onSelectTag: (String?) -> Unit,
    onOpenManageAreas: () -> Unit,
    onSelectChecklistCategory: (String) -> Unit = {},
    onOpenManageChecklistCategories: () -> Unit = {},
    onSelectPhotoCategory: (String) -> Unit = {},
    onOpenManagePhotoCategories: () -> Unit = {},
    onSignOut: () -> Unit,
    onOpenGeminiAi: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val user = Firebase.auth.currentUser
    val userEmail = user?.email ?: "Homekeeper"
    val displayName = user?.displayName?.ifBlank { null } ?: userEmail.substringBefore("@")

    val pendingTasks = allTasks.filter { !it.isCompleted }
    val todayCount = pendingTasks.count { it.dueDate.contains("Today", ignoreCase = true) || it.priority == "Urgent" }
    val next7DaysCount = pendingTasks.count { it.dueDate.isNotBlank() }
    val highPriorityCount = pendingTasks.count { it.priority == "High" || it.priority == "Urgent" }
    val completedCount = allTasks.count { it.isCompleted }

    // Distinct tags in tasks
    val allTags = allTasks.flatMap { it.tags }.map { it.removePrefix("#") }.distinct()

    var isChecklistCatsExpanded by remember { mutableStateOf(true) }
    var isPhotoCatsExpanded by remember { mutableStateOf(true) }

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(310.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp)
        ) {
            // User Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("drawer_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ExitToApp,
                        contentDescription = "Sign Out",
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Dedicated Universal Gemini AI Card in Drawer
            Surface(
                onClick = onOpenGeminiAi,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("drawer_gemini_ai_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Ask Gemini AI",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "AI",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = "Ask any question on any topic",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(10.dp))

            // Section: Smart Lists
            Text(
                text = "SMART LISTS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            SmartListDrawerItem(
                title = "All Chores",
                icon = Icons.Default.Inbox,
                iconTint = Color(0xFF1E88E5),
                count = pendingTasks.size,
                selected = currentTab == TickTickTab.TASKS && selectedArea == null && selectedTag == null && currentSmartFilter == SmartListFilter.ALL,
                onClick = { onSelectSmartFilter(SmartListFilter.ALL) }
            )

            SmartListDrawerItem(
                title = "Today",
                icon = Icons.Default.Today,
                iconTint = Color(0xFF0D9488),
                count = todayCount,
                selected = currentTab == TickTickTab.TASKS && selectedArea == null && selectedTag == null && currentSmartFilter == SmartListFilter.TODAY,
                onClick = { onSelectSmartFilter(SmartListFilter.TODAY) }
            )

            SmartListDrawerItem(
                title = "Next 7 Days",
                icon = Icons.Default.CalendarMonth,
                iconTint = Color(0xFF7C3AED),
                count = next7DaysCount,
                selected = currentTab == TickTickTab.TASKS && selectedArea == null && selectedTag == null && currentSmartFilter == SmartListFilter.NEXT_7_DAYS,
                onClick = { onSelectSmartFilter(SmartListFilter.NEXT_7_DAYS) }
            )

            SmartListDrawerItem(
                title = "High Priority",
                icon = Icons.Default.Star,
                iconTint = Color(0xFFD97706),
                count = highPriorityCount,
                selected = currentTab == TickTickTab.TASKS && selectedArea == null && selectedTag == null && currentSmartFilter == SmartListFilter.HIGH_PRIORITY,
                onClick = { onSelectSmartFilter(SmartListFilter.HIGH_PRIORITY) }
            )

            SmartListDrawerItem(
                title = "Completed",
                icon = Icons.Default.CheckCircle,
                iconTint = Color(0xFF16A34A),
                count = completedCount,
                selected = currentTab == TickTickTab.TASKS && selectedArea == null && selectedTag == null && currentSmartFilter == SmartListFilter.COMPLETED,
                onClick = { onSelectSmartFilter(SmartListFilter.COMPLETED) }
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            // Section: Checklist Categories
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isChecklistCatsExpanded = !isChecklistCatsExpanded }
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .testTag("drawer_checklist_categories_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isChecklistCatsExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                        contentDescription = if (isChecklistCatsExpanded) "Collapse checklist categories" else "Expand checklist categories",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "CHECKLIST CATEGORIES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenManageChecklistCategories,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("drawer_edit_checklist_categories_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit or delete checklist categories",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onOpenManageChecklistCategories,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("drawer_add_checklist_categories_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Manage or add checklist categories",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (isChecklistCatsExpanded) {
                checklistCategories.forEach { cat ->
                    val isSelected = currentTab == TickTickTab.CHECKLIST &&
                        selectedChecklistCategory?.equals(cat, ignoreCase = true) == true
                    val catCount = checklistItems.count {
                        it.category.ifBlank { "General" }.equals(cat, ignoreCase = true)
                    }
                    val tagKey = cat.lowercase().replace(" ", "_").replace("&", "and")
                    NavigationDrawerItem(
                        label = { Text(cat, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.FactCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        badge = {
                            if (catCount > 0) {
                                Text(
                                    text = catCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        selected = isSelected,
                        onClick = { onSelectChecklistCategory(cat) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_checklist_cat_$tagKey"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            // Section: Photo Categories
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isPhotoCatsExpanded = !isPhotoCatsExpanded }
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .testTag("drawer_photo_categories_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isPhotoCatsExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                        contentDescription = if (isPhotoCatsExpanded) "Collapse photo categories" else "Expand photo categories",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "PHOTO CATEGORIES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenManagePhotoCategories,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("drawer_edit_photo_categories_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit or delete photo categories",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onOpenManagePhotoCategories,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("drawer_add_photo_categories_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Manage or add photo categories",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (isPhotoCatsExpanded) {
                photoCategories.forEach { cat ->
                    val isSelected = currentTab == TickTickTab.PHOTOS &&
                        selectedPhotoCategory?.equals(cat, ignoreCase = true) == true
                    val catCount = allPhotos.count {
                        !it.isDeleted && it.category.ifBlank { "General" }.equals(cat, ignoreCase = true)
                    }
                    val tagKey = cat.lowercase().replace(" ", "_").replace("&", "and")
                    NavigationDrawerItem(
                        label = { Text(cat, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        badge = {
                            if (catCount > 0) {
                                Text(
                                    text = catCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        selected = isSelected,
                        onClick = { onSelectPhotoCategory(cat) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_photo_cat_$tagKey"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            // Section: House Areas / Lists
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "HOUSE AREAS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.outline
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenManageAreas,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit area names",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onOpenManageAreas,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add house area",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            allAreas.forEach { area ->
                val isSelected = currentTab == TickTickTab.TASKS && selectedArea?.equals(area.name, ignoreCase = true) == true
                val areaCount = pendingTasks.count { it.area.equals(area.name, ignoreCase = true) }
                val parsedColor = try {
                    Color(android.graphics.Color.parseColor(area.colorHex))
                } catch (e: Exception) {
                    MaterialTheme.colorScheme.primary
                }

                NavigationDrawerItem(
                    label = { Text(area.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(parsedColor)
                        )
                    },
                    badge = {
                        if (areaCount > 0) {
                            Text(
                                text = areaCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    selected = isSelected,
                    onClick = { onSelectArea(area.name) },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            NavigationDrawerItem(
                label = { Text("+ Add Custom Area / List", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary) },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add custom area or list",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                selected = false,
                onClick = onOpenManageAreas,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("drawer_add_custom_area_button")
            )

            // Section: Tags
            if (allTags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "TAGS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )

                allTags.forEach { tag ->
                    val isSelected = currentTab == TickTickTab.TASKS && selectedTag?.equals(tag, ignoreCase = true) == true
                    val tagCount = pendingTasks.count { it.tags.any { t -> t.removePrefix("#").equals(tag, ignoreCase = true) } }

                    NavigationDrawerItem(
                        label = { Text("#$tag", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Default.Tag, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        badge = {
                            if (tagCount > 0) {
                                Text(
                                    text = tagCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        selected = isSelected,
                        onClick = { onSelectTag(tag) },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartListDrawerItem(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = { Text(title) },
        icon = { Icon(imageVector = icon, contentDescription = null, tint = iconTint) },
        badge = {
            if (count > 0) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
        shape = RoundedCornerShape(12.dp)
    )
}
