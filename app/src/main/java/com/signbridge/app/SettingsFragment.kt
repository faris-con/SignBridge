package com.signbridge.app

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.signbridge.app.data.Session
import kotlinx.coroutines.launch

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val activity = requireActivity() as MainActivity
        activity.setNavVisible(true)
        activity.selectTab("set")

        view.findViewById<View>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }

        val tvAccountName = view.findViewById<TextView>(R.id.tvAccountName)
        val tvAccountEmail = view.findViewById<TextView>(R.id.tvAccountEmail)
        val btnAccount = view.findViewById<MaterialButton>(R.id.btnAccount)

        val stored = Session.stored(requireContext())
        if (stored == null) {
            tvAccountName.text = "Guest"
            tvAccountEmail.text = "Not signed in - sentences stay on this phone"
            btnAccount.text = "Sign In"
            btnAccount.setOnClickListener {
                activity.openRoot(AuthFragment(), null)
                activity.setNavVisible(false)
            }
        } else {
            tvAccountName.text = stored.name.ifBlank { stored.email }
            tvAccountEmail.text = stored.email
            btnAccount.text = "Sign Out"
            btnAccount.setOnClickListener {
                btnAccount.isEnabled = false
                btnAccount.text = "Signing out..."
                viewLifecycleOwner.lifecycleScope.launch { activity.signOut() }
            }
        }

        val segLight = view.findViewById<MaterialButton>(R.id.segLight)
        val segDark = view.findViewById<MaterialButton>(R.id.segDark)
        val segSystem = view.findViewById<MaterialButton>(R.id.segSystem)
        val segEn = view.findViewById<MaterialButton>(R.id.segEn)
        val segAr = view.findViewById<MaterialButton>(R.id.segAr)
        val seek = view.findViewById<SeekBar>(R.id.seekConfirm)
        val tvThreshold = view.findViewById<TextView>(R.id.tvThreshold)

        fun paint() {
            val theme = Prefs.themeName(requireContext())
            val lang = Prefs.ttsLang(requireContext())
            markSelected(segLight, theme == "light")
            markSelected(segDark, theme == "dark")
            markSelected(segSystem, theme == "system")
            markSelected(segEn, lang == "en")
            markSelected(segAr, lang == "ar")
            seek.progress = Prefs.confirmFrames(requireContext())
            tvThreshold.text = "Hold a sign for " + seek.progress + " frames to add the letter."
        }

        fun applyTheme(name: String) {
            Prefs.setThemeName(requireContext(), name)
            AppCompatDelegate.setDefaultNightMode(
                when (name) {
                    "light" -> AppCompatDelegate.MODE_NIGHT_NO
                    "dark" -> AppCompatDelegate.MODE_NIGHT_YES
                    else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                }
            )
            paint()
        }

        segLight.setOnClickListener { applyTheme("light") }
        segDark.setOnClickListener { applyTheme("dark") }
        segSystem.setOnClickListener { applyTheme("system") }

        segEn.setOnClickListener {
            Prefs.setTtsLang(requireContext(), "en")
            paint()
        }
        segAr.setOnClickListener {
            Prefs.setTtsLang(requireContext(), "ar")
            paint()
        }

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                tvThreshold.text = "Hold a sign for " + value + " frames to add the letter."
            }

            override fun onStartTrackingTouch(bar: SeekBar) {}
            override fun onStopTrackingTouch(bar: SeekBar) {
                Prefs.setConfirmFrames(requireContext(), bar.progress.coerceAtLeast(5))
            }
        })

        paint()
    }

    private fun markSelected(button: MaterialButton, selected: Boolean) {
        val context = requireContext()
        if (selected) {
            button.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.pri))
            button.setTextColor(ContextCompat.getColor(context, R.color.white))
        } else {
            button.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.tint))
            button.setTextColor(ContextCompat.getColor(context, R.color.tx))
        }
    }
}
