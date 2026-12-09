package com.signbridge.app

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment

class LetterFragment : Fragment(R.layout.fragment_letter) {

    private var index = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        index = arguments?.getInt("index", 0) ?: 0
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        (requireActivity() as MainActivity).setNavVisible(true)

        view.findViewById<View>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<View>(R.id.btnPrev).setOnClickListener { show(index - 1) }
        view.findViewById<View>(R.id.btnNext).setOnClickListener { show(index + 1) }
        view.findViewById<View>(R.id.btnPractice).setOnClickListener {
            (requireActivity() as MainActivity).open(RecognizeFragment())
        }
        show(index)
    }

    private fun show(i: Int) {
        val size = AslData.letters.size
        index = ((i % size) + size) % size
        val letter = AslData.letters[index]
        val v = view ?: return
        v.findViewById<TextView>(R.id.tvBigLetter).text = letter
        v.findViewById<TextView>(R.id.tvLetterName).text = "Letter " + letter
        v.findViewById<TextView>(R.id.tvHowTo).text = AslData.howToFor(letter)
    }

    companion object {
        fun newInstance(index: Int): LetterFragment {
            val f = LetterFragment()
            f.arguments = Bundle().apply { putInt("index", index) }
            return f
        }
    }
}
