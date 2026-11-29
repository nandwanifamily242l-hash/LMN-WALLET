package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class HouseArea(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val iconName: String = "home", // "kitchen", "living_room", "bedroom", "bathroom", "yard", "garage", "laundry", "dining"
    val colorHex: String = "#0E736F",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    companion object {
        val DEFAULT_AREAS = listOf(
            HouseArea(id = "kitchen", name = "Kitchen", iconName = "kitchen", colorHex = "#E65100"),
            HouseArea(id = "living_room", name = "Living Room", iconName = "living_room", colorHex = "#1E88E5"),
            HouseArea(id = "bedroom", name = "Bedrooms", iconName = "bedroom", colorHex = "#7B1FA2"),
            HouseArea(id = "bathroom", name = "Bathrooms", iconName = "bathroom", colorHex = "#00897B"),
            HouseArea(id = "backyard", name = "Backyard / Garden", iconName = "yard", colorHex = "#43A047"),
            HouseArea(id = "garage", name = "Garage / Basement", iconName = "garage", colorHex = "#546E7A"),
            HouseArea(id = "laundry", name = "Laundry Room", iconName = "laundry", colorHex = "#0288D1")
        )
    }
}
