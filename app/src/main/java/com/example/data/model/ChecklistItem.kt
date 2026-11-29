package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class ChecklistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "General",
    val caption: String = "",
    val imageBase64: String = "",
    val checked: Boolean = false,
    val checkedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isTextNote(): Boolean = imageBase64.isBlank()

    companion object {
        val DEFAULT_CATEGORIES = listOf(
            "General",
            "Groceries",
            "Shopping",
            "Packing",
            "Medicine",
            "Home Supplies"
        )
    }
}
