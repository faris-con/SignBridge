package com.signbridge.app

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager

class MainActivity : AppCompatActivity() {

    private lateinit var nav: LinearLayout
    private lateinit var navHome: LinearLayout
    private lateinit var navLearn: LinearLayout
    private lateinit var navMsgs: LinearLayout
    private lateinit var navSet: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(Prefs.nightMode(this))
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        nav = findViewById(R.id.nav)
        navHome = findViewById(R.id.navHome)
        navLearn = findViewById(R.id.navLearn)
        navMsgs = findViewById(R.id.navMsgs)
        navSet = findViewById(R.id.navSet)

        navHome.setOnClickListener { openRoot(HomeFragment(), "home") }
        navLearn.setOnClickListener { openRoot(LearnFragment(), "learn") }
        navMsgs.setOnClickListener { openRoot(MessagesFragment(), "msgs") }
        navSet.setOnClickListener { openRoot(SettingsFragment(), "set") }

        if (savedInstanceState == null) {
            open(WelcomeFragment(), false)
        }
    }

    /** Push a screen on top of the current one. */
    fun open(fragment: Fragment, addToBackStack: Boolean = true) {
        val tx = supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.container, fragment)
        if (addToBackStack) tx.addToBackStack(null)
        tx.commit()
    }

    /** Show a bottom-bar destination and clear the back stack. */
    fun openRoot(fragment: Fragment, tab: String? = null) {
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        open(fragment, false)
        setNavVisible(true)
        if (tab != null) selectTab(tab)
    }

    fun setNavVisible(visible: Boolean) {
        nav.visibility = if (visible) View.VISIBLE else View.GONE
    }

    fun selectTab(tab: String) {
        val pri = ContextCompat.getColor(this, R.color.pri)
        val tx2 = ContextCompat.getColor(this, R.color.tx2)
        val items = mapOf(
            "home" to (navHome to R.id.navHomeLabel),
            "learn" to (navLearn to R.id.navLearnLabel),
            "msgs" to (navMsgs to R.id.navMsgsLabel),
            "set" to (navSet to R.id.navSetLabel)
        )
        for ((key, pair) in items) {
            val label = pair.first.findViewById<TextView>(pair.second)
            label.setTextColor(if (key == tab) pri else tx2)
        }
    }
}
