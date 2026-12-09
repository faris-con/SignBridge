package com.signbridge.app

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment

class ResultFragment : Fragment(R.layout.fragment_result) {

    private var score = 0
    private var total = 5

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        score = arguments?.getInt("score", 0) ?: 0
        total = arguments?.getInt("total", 5) ?: 5
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val activity = requireActivity() as MainActivity
        activity.setNavVisible(false)

        view.findViewById<TextView>(R.id.tvResult).text = score.toString() + " / " + total
        view.findViewById<TextView>(R.id.tvResultMsg).text = when {
            score >= total - 1 -> "Excellent! You know your letters."
            score >= total / 2 -> "Good effort. Keep practicing."
            else -> "Keep going. Review the Learn section."
        }
        view.findViewById<View>(R.id.btnAgain).setOnClickListener { activity.openRoot(QuizFragment(), null) }
        view.findViewById<View>(R.id.btnHome).setOnClickListener { activity.openRoot(HomeFragment(), "home") }
    }

    companion object {
        fun newInstance(score: Int, total: Int): ResultFragment {
            val f = ResultFragment()
            f.arguments = Bundle().apply {
                putInt("score", score)
                putInt("total", total)
            }
            return f
        }
    }
}
