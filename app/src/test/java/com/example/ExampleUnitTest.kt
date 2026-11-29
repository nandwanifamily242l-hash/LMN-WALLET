package com.example

import com.example.data.model.AreaPhoto
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun testYouTubeUrlParsing() {
        val photoWatch = AreaPhoto(videoUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertTrue(photoWatch.hasVideo())
        assertTrue(photoWatch.isYouTube())
        assertFalse(photoWatch.isInstagram())
        assertEquals("dQw4w9WgXcQ", photoWatch.getYouTubeVideoId())

        val photoShorts = AreaPhoto(videoUrl = "https://youtube.com/shorts/5k8q4XzD1bc?feature=share")
        assertTrue(photoShorts.isYouTube())
        assertEquals("5k8q4XzD1bc", photoShorts.getYouTubeVideoId())

        val photoYoutuBe = AreaPhoto(videoUrl = "https://youtu.be/dQw4w9WgXcQ")
        assertTrue(photoYoutuBe.isYouTube())
        assertEquals("dQw4w9WgXcQ", photoYoutuBe.getYouTubeVideoId())
    }

    @Test
    fun testInstagramUrlParsing() {
        val photoReel = AreaPhoto(videoUrl = "https://www.instagram.com/reel/C3b4Z0s/")
        assertTrue(photoReel.hasVideo())
        assertTrue(photoReel.isInstagram())
        assertFalse(photoReel.isYouTube())
        assertEquals("https://www.instagram.com/reel/C3b4Z0s/embed/", photoReel.getInstagramEmbedUrl())

        val photoPostWithParams = AreaPhoto(videoUrl = "https://www.instagram.com/p/C3b4Z0s?utm_source=ig_web_copy_link")
        assertTrue(photoPostWithParams.isInstagram())
        assertEquals("https://www.instagram.com/p/C3b4Z0s/embed/", photoPostWithParams.getInstagramEmbedUrl())
    }
}
