package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class HouseholdTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val area: String = "Living Room",
    val assignedToName: String = "",
    val assignedToPhone: String = "",
    val phoneNumbers: List<String> = emptyList(), // 1 to 4 phone numbers in senders/recipients list
    val reminderTimeMillis: Long? = null, // Scheduled reminder timestamp
    val reminderMessage: String = "", // Customized scheduled text message
    val priority: String = "Medium", // "Low", "Medium", "High", "Urgent"
    @get:PropertyName("isCompleted")
    @PropertyName("isCompleted")
    val isCompleted: Boolean = false,
    val dueDate: String = "",
    val imageBase64: String = "",
    val tags: List<String> = emptyList(),
    val subtasks: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    /**
     * Returns up to 4 non-blank phone numbers configured for this task.
     */
    fun getAllPhoneNumbers(): List<String> {
        val list = mutableListOf<String>()
        if (phoneNumbers.isNotEmpty()) {
            list.addAll(phoneNumbers.filter { it.isNotBlank() })
        } else if (assignedToPhone.isNotBlank()) {
            list.add(assignedToPhone.trim())
        }
        return list.distinct().take(4)
    }
}
