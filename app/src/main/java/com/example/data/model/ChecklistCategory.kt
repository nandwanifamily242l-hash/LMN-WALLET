package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class ChecklistCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserCategoryPrefs(
    val hiddenChecklistDefaults: List<String> = emptyList(),
    val hiddenPhotoDefaults: List<String> = emptyList(),
    val customPhotoCategories: List<String> = emptyList()
)

