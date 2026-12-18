package com.signbridge.app

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import com.signbridge.app.data.AppError
import com.signbridge.app.data.Session
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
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
 * Renders the account screens to PNG so the layout can be looked at without a phone.
 * These tests never touch the network: the guest session and the form checks are local.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w393dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountScreensTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        Session.signOut(context)
        Prefs.clearMessages(context)
    }

    @After
    fun tearDown() {
        Session.signOut(context)
        Prefs.clearMessages(context)
    }

    @Test
    fun messagesScreenShowsTheSavedSentences() {
        Session.continueAsGuest(context)
        Prefs.addMessage(context, "HELLO WORLD", 1797075004000L)
        Prefs.addMessage(context, "THANK YOU", 1797066000000L)
        Prefs.addMessage(context, "GOOD MORNING", 1797020000000L)

        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val fragment = MessagesFragment()
        activity.supportFragmentManager.beginTransaction().replace(R.id.container, fragment).commitNow()

        val recycler = fragment.requireView().findViewById<RecyclerView>(R.id.rvMessages)
        awaitUntil("the list to load") { recycler.adapter?.itemCount == 3 }
        assertEquals(
            "Guest session - these stay on this phone",
            fragment.requireView().findViewById<TextView>(R.id.tvAccount).text.toString()
        )
        render(activity, "30_messages")
    }

    @Test
    fun settingsShowsTheSignedInAccountAndSignOut() {
        Session.save(context, "11111111-2222-3333-4444-555555555555", "faris@example.com", "Faris Nabil", "access-1", "refresh-1", System.currentTimeMillis() + 3_600_000)

        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val fragment = SettingsFragment()
        activity.supportFragmentManager.beginTransaction().replace(R.id.container, fragment).commitNow()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("Faris Nabil", fragment.requireView().findViewById<TextView>(R.id.tvAccountName).text.toString())
        assertEquals("faris@example.com", fragment.requireView().findViewById<TextView>(R.id.tvAccountEmail).text.toString())
        render(activity, "31_settings_account")
    }

    @Test
    fun signupFormRefusesAnEmptyFormWithoutAnyNetworkCall() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val fragment = AuthFormFragment.newInstance(true)
        activity.supportFragmentManager.beginTransaction().replace(R.id.container, fragment).commitNow()

        fragment.requireView().findViewById<View>(R.id.btnSubmit).performClick()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(
            AppError.EMPTY_NAME.text,
            fragment.requireView().findViewById<TextView>(R.id.tvError).text.toString()
        )
        render(activity, "32_signup_empty")
    }

    @Test
    fun signupFormWithADuplicateEmailLooksLikeThis() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val fragment = AuthFormFragment.newInstance(true)
        activity.supportFragmentManager.beginTransaction().replace(R.id.container, fragment).commitNow()

        val view = fragment.requireView()
        view.findViewById<EditText>(R.id.etName).setText("Faris Nabil")
        view.findViewById<EditText>(R.id.etEmail).setText("faris@example.com")
        view.findViewById<EditText>(R.id.etPassword).setText("password1")
        view.findViewById<EditText>(R.id.etConfirm).setText("password1")
        // The words the server's "user_already_exists" answer becomes; see AppError.
        view.findViewById<TextView>(R.id.tvError).text = AppError.EMAIL_TAKEN.text
        render(activity, "33_signup_duplicate_email")
    }

    @Test
    fun theLoginFormHidesTheSignupFields() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val fragment = AuthFormFragment.newInstance(false)
        activity.supportFragmentManager.beginTransaction().replace(R.id.container, fragment).commitNow()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(View.GONE, fragment.requireView().findViewById<View>(R.id.etConfirm).visibility)
        assertEquals(View.GONE, fragment.requireView().findViewById<View>(R.id.etName).visibility)
        assertEquals(View.GONE, fragment.requireView().findViewById<View>(R.id.tvPasswordHint).visibility)
        render(activity, "34_login")
    }

    private fun awaitUntil(what: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(25)
        }
        throw AssertionError("timed out waiting for " + what)
    }

    private fun render(activity: Activity, name: String) {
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
        val dir = File("build/screenshots")
        dir.mkdirs()
        FileOutputStream(File(dir, name + ".png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        println("captured " + name + " " + width + "x" + height)
    }
}
