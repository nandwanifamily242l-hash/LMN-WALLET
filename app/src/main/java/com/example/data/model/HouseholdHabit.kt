package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class HouseholdHabit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val area: String = "Kitchen",
    val frequency: String = "Daily",
    val streak: Int = 0,
    val lastCompletedDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    companion object {
        val DEFAULT_HABITS = listOf(
            HouseholdHabit(id = "habit_dishes", title = "Wash & Put Away Dishes", area = "Kitchen", frequency = "Daily", streak = 3),
            HouseholdHabit(id = "habit_bed", title = "Make the Bed", area = "Bedrooms", frequency = "Daily", streak = 5),
            HouseholdHabit(id = "habit_plants", title = "Water Indoor Plants", area = "Living Room", frequency = "Daily", streak = 2),
            HouseholdHabit(id = "habit_trash", title = "Empty Trash & Compost Bins", area = "Kitchen", frequency = "Daily", streak = 7),
            HouseholdHabit(id = "habit_tidy", title = "10-Minute Night Tidy Up", area = "Living Room", frequency = "Daily", streak = 4)
        )
    }
}
