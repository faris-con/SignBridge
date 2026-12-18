package com.signbridge.app

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.signbridge.app.data.AccountManager
import java.util.Calendar

class HomeFragment : Fragment(R.layout.fragment_home) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val activity = requireActivity() as MainActivity
        activity.setNavVisible(true)
        activity.selectTab("home")

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 4..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
        val name = AccountManager(requireContext()).displayName()
        view.findViewById<TextView>(R.id.tvGreeting).text =
            if (name.isBlank()) greeting else greeting + ", " + name

        view.findViewById<View>(R.id.cardRecognize).setOnClickListener { activity.open(RecognizeFragment()) }
        view.findViewById<View>(R.id.cardLearn).setOnClickListener { activity.open(LearnFragment()) }
        view.findViewById<View>(R.id.cardQuiz).setOnClickListener { activity.open(QuizFragment()) }
        view.findViewById<View>(R.id.cardMsgs).setOnClickListener { activity.open(MessagesFragment()) }
        view.findViewById<View>(R.id.cardSettings).setOnClickListener { activity.open(SettingsFragment()) }
    }
}
