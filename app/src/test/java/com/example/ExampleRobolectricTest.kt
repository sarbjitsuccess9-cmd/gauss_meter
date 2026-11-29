package com.example

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExampleRobolectricTest {

    @Test
    fun `manifest and string resources enforce Gauss Power branding and 100 percent offline rules`() {
        val manifestFile = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        ).firstOrNull { it.exists() }

        assertTrue("AndroidManifest.xml should exist", manifestFile != null)
        val manifestText = manifestFile!!.readText()
        assertFalse(
            "App must be 100% offline with no INTERNET permission",
            manifestText.contains("android.permission.INTERNET")
        )
        assertFalse(
            "App must not request CAMERA permission",
            manifestText.contains("android.permission.CAMERA")
        )
        assertTrue(
            "VIBRATE permission should be declared for optional haptics/alarms",
            manifestText.contains("android.permission.VIBRATE")
        )

        val stringsFile = listOf(
            File("src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml")
        ).firstOrNull { it.exists() }
        assertTrue("strings.xml should exist", stringsFile != null)
        assertTrue(
            "app_name must be Gauss Power",
            stringsFile!!.readText().contains("<string name=\"app_name\">Gauss Power</string>")
        )
    }
}
