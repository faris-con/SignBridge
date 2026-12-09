package com.signbridge.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MessagesFragment : Fragment(R.layout.fragment_messages) {

    private lateinit var speaker: Speaker
    private var adapter: MessageAdapter? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val activity = requireActivity() as MainActivity
        activity.setNavVisible(true)
        activity.selectTab("msgs")

        speaker = Speaker(requireContext())
        speaker.setLanguage(Prefs.ttsLang(requireContext()))

        view.findViewById<View>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }

        val rv = view.findViewById<RecyclerView>(R.id.rvMessages)
        val empty = view.findViewById<View>(R.id.emptyState)
        rv.layoutManager = LinearLayoutManager(requireContext())

        val list = Prefs.messages(requireContext())
        empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        rv.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE

        adapter = MessageAdapter(list,
            onSpeak = { text -> speaker.speak(text) },
            onDelete = { position ->
                Prefs.deleteMessage(requireContext(), position)
                refresh(rv, empty)
            })
        rv.adapter = adapter
    }

    private fun refresh(rv: RecyclerView, empty: View) {
        val list = Prefs.messages(requireContext())
        empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        rv.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
        rv.adapter = MessageAdapter(list,
            onSpeak = { text -> speaker.speak(text) },
            onDelete = { position ->
                Prefs.deleteMessage(requireContext(), position)
                refresh(rv, empty)
            })
    }

    override fun onDestroyView() {
        speaker.shutdown()
        super.onDestroyView()
    }

    private class MessageAdapter(
        val items: List<Prefs.Saved>,
        val onSpeak: (String) -> Unit,
        val onDelete: (Int) -> Unit
    ) : RecyclerView.Adapter<MessageAdapter.Holder>() {

        class Holder(v: View) : RecyclerView.ViewHolder(v) {
            val text: TextView = v.findViewById(R.id.tvText)
            val time: TextView = v.findViewById(R.id.tvTime)
            val speak: View = v.findViewById(R.id.btnSpeakAgain)
            val delete: View = v.findViewById(R.id.btnDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_message, parent, false)
            return Holder(v)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.text.text = item.text
            holder.time.text = item.time
            holder.speak.setOnClickListener { onSpeak(item.text) }
            holder.delete.setOnClickListener { onDelete(holder.bindingAdapterPosition) }
        }
    }
}
