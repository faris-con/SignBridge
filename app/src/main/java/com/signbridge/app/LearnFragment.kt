package com.signbridge.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class LearnFragment : Fragment(R.layout.fragment_learn) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val activity = requireActivity() as MainActivity
        activity.setNavVisible(true)
        activity.selectTab("learn")

        view.findViewById<View>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }

        val rv = view.findViewById<RecyclerView>(R.id.rvLetters)
        rv.layoutManager = GridLayoutManager(requireContext(), 3)
        rv.adapter = LetterAdapter { index ->
            (requireActivity() as MainActivity).open(LetterFragment.newInstance(index))
        }
    }

    private class LetterAdapter(val onClick: (Int) -> Unit) :
        RecyclerView.Adapter<LetterAdapter.Holder>() {

        class Holder(v: View) : RecyclerView.ViewHolder(v) {
            val letter: TextView = v.findViewById(R.id.tvLetter)
            val cap: TextView = v.findViewById(R.id.tvLetterCap)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_letter, parent, false)
            return Holder(v)
        }

        override fun getItemCount(): Int = AslData.letters.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val letter = AslData.letters[position]
            holder.letter.text = letter
            holder.cap.text = "Letter " + letter
            holder.itemView.setOnClickListener { onClick(position) }
        }
    }
}
