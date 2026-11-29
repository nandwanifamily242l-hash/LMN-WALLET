package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class AreaPhoto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val area: String = "",
    val caption: String = "",
    val category: String = "General",
    val notes: String = "",
    val videoUrl: String = "", // Primary or legacy YouTube/Instagram embedded video link
    val videoUrls: List<String> = emptyList(), // Multi-video link support (up to 20 links)
    val imageBase64: String = "",
    val imagesBase64: List<String> = emptyList(), // Multi-photo support (up to 10 photos)
    @get:PropertyName("isDeleted")
    @PropertyName("isDeleted")
    val isDeleted: Boolean = false, // Soft-delete flag for Recycle Bin
    @ServerTimestamp val deletedAt: Timestamp? = null, // When the note was sent to Recycle Bin
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun getAllImages(): List<String> {
        val list = mutableListOf<String>()
        if (imagesBase64.isNotEmpty()) {
            list.addAll(imagesBase64.filter { it.isNotBlank() })
        }
        if (list.isEmpty() && imageBase64.isNotBlank()) {
            list.add(imageBase64)
        }
        return list
    }

    fun getPrimaryImage(): String {
        return getAllImages().firstOrNull() ?: imageBase64
    }

    fun getAllVideoUrls(): List<String> {
        val list = mutableListOf<String>()
        if (videoUrls.isNotEmpty()) {
            list.addAll(videoUrls.filter { it.isNotBlank() })
        }
        if (list.isEmpty() && videoUrl.isNotBlank()) {
            list.add(videoUrl.trim())
        }
        return list.distinct().take(20)
    }

    fun getPrimaryVideoUrl(): String {
        return getAllVideoUrls().firstOrNull() ?: videoUrl.trim()
    }

    fun getTotalMediaCount(): Int {
        val photosCount = getAllImages().size
        val videosCount = getAllVideoUrls().size
        return photosCount + videosCount
    }

    fun hasVideo(): Boolean = getAllVideoUrls().isNotEmpty()

    fun isYouTube(targetUrl: String = ""): Boolean {
        val u = if (targetUrl.isNotBlank()) targetUrl else getPrimaryVideoUrl()
        val lower = u.lowercase()
        return lower.contains("youtube.com") || lower.contains("youtu.be")
    }

    fun isInstagram(targetUrl: String = ""): Boolean {
        val u = if (targetUrl.isNotBlank()) targetUrl else getPrimaryVideoUrl()
        val lower = u.lowercase()
        return lower.contains("instagram.com") || lower.contains("instagr.am")
    }

    fun getYouTubeVideoId(targetUrl: String = ""): String? {
        val u = if (targetUrl.isNotBlank()) targetUrl else getPrimaryVideoUrl()
        if (!isYouTube(u)) return null
        val url = u.trim()
        val patterns = listOf(
            Regex("(?:watch\\?v=|/shorts/|/embed/|youtu\\.be/)([a-zA-Z0-9_-]{11})"),
            Regex("^[a-zA-Z0-9_-]{11}$")
        )
        for (pattern in patterns) {
            val match = pattern.find(url)
            if (match != null) {
                return match.groupValues.getOrNull(1) ?: match.value
            }
        }
        return null
    }

    fun getInstagramEmbedUrl(targetUrl: String = ""): String? {
        val u = if (targetUrl.isNotBlank()) targetUrl else getPrimaryVideoUrl()
        if (!isInstagram(u)) return null
        val clean = u.trim().split("?").firstOrNull() ?: u.trim()
        val formatted = if (clean.endsWith("/")) clean else "$clean/"
        return "${formatted}embed/"
    }

    fun getVideoPlatformName(targetUrl: String = ""): String {
        val u = if (targetUrl.isNotBlank()) targetUrl else getPrimaryVideoUrl()
        return when {
            isYouTube(u) -> "YouTube"
            isInstagram(u) -> "Instagram Reel"
            else -> "Video Link"
        }
    }

    companion object {
        val DEFAULT_CATEGORIES = listOf(
            "General",
            "Appliances & Specs",
            "Before & After",
            "Maintenance & Repair",
            "Paint & Decor",
            "Pantry & Storage",
            "Inspection",
            "Receipt & Warranty"
        )
    }
}
