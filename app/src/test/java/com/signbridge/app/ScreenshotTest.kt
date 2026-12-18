package com.signbridge.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.fragment.app.Fragment
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the real screens to PNG so the UI can be checked without a phone.
 * Not part of the app: this only runs on the build machine.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w393dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    @Test
    @Config(sdk = [33], qualifiers = "w393dp-h800dp-night-xhdpi")
    fun captureDarkScreens() {
        capture(listOf(
            "20_home_dark" to HomeFragment(),
            "21_recognize_dark" to RecognizeFragment(),
            "22_settings_dark" to SettingsFragment(),
            "23_letter_dark" to LetterFragment.newInstance(0)
        ), "dark")
    }

    @Test
    fun captureAllScreens() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val dir = File("build/screenshots")
        dir.mkdirs()

        val screens: List<Pair<String, Fragment>> = listOf(
            "01_welcome" to WelcomeFragment(),
            "02_how" to HowFragment(),
            "03_auth" to AuthFragment(),
            "04_signup" to AuthFormFragment.newInstance(true),
            "05_home" to HomeFragment(),
            "06_recognize" to RecognizeFragment(),
            "07_learn" to LearnFragment(),
            "08_letter" to LetterFragment.newInstance(0),
            "09_quiz" to QuizFragment(),
            "10_messages" to MessagesFragment(),
            "11_settings" to SettingsFragment(),
            "12_result" to ResultFragment.newInstance(4, 5)
        )

        capture(screens, "light")
    }

    private fun capture(screens: List<Pair<String, Fragment>>, tag: String) {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val dir = File("build/screenshots")
        dir.mkdirs()
        for ((name, fragment) in screens) {
            activity.supportFragmentManager.beginTransaction()
                .replace(R.id.container, fragment)
                .commitNow()
            shadowOf(Looper.getMainLooper()).idle()
            val root = activity.window.decorView
            val width = if (root.width > 0) root.width else 786
            val height = if (root.height > 0) root.height else 1600
            if (root.width == 0) {
                root.measure(
                    View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
                )
                root.layout(0, 0, width, height)
            }
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(0xFFFFFFFF.toInt())
            root.draw(canvas)
            FileOutputStream(File(dir, name + ".png")).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            println("captured " + name + " " + width + "x" + height)
        }
    }
}
