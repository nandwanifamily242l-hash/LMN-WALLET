package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class SharedChecklist(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "Shared Checklist",
    val shareCode: String = "",
    val scopeCategory: String = "All",
    val allowMark: Boolean = true,
    val allowAddEdit: Boolean = true,
    @get:PropertyName("isActive")
    @PropertyName("isActive")
    val isActive: Boolean = true,
    val categories: List<String> = emptyList(),
    val memberIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class SharedChecklistItem(
    @DocumentId val id: String = "",
    val shareCode: String = "",
    val ownerId: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    val updatedByUid: String = "",
    val updatedByName: String = "",
    val category: String = "General",
    val caption: String = "",
    val imageBase64: String = "",
    val checked: Boolean = false,
    val checkedAtMillis: Long = 0L,
    val allowLinkView: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toChecklistItem(): ChecklistItem = ChecklistItem(
        id = id,
        userId = createdByUid,
        category = category,
        caption = caption,
        imageBase64 = imageBase64,
        checked = checked,
        checkedAtMillis = checkedAtMillis,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
