package com.signbridge.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.signbridge.app.data.AppError
import com.signbridge.app.data.AppErrorException
import com.signbridge.app.data.AccountManager
import com.signbridge.app.data.MessagesRepository
import com.signbridge.app.data.Session
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The sentences saved from the camera screen, for the account that is signed in. */
class MessagesFragment : Fragment(R.layout.fragment_messages) {

    private lateinit var speaker: Speaker
    private lateinit var rv: RecyclerView
    private lateinit var empty: View
    private lateinit var tvAccount: TextView
    private lateinit var tvStatus: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val activity = requireActivity() as MainActivity
        activity.setNavVisible(true)
        activity.selectTab("msgs")

        speaker = Speaker(requireContext())
        speaker.setLanguage(Prefs.ttsLang(requireContext()))

        view.findViewById<View>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }

        rv = view.findViewById(R.id.rvMessages)
        empty = view.findViewById(R.id.emptyState)
        tvAccount = view.findViewById(R.id.tvAccount)
        tvStatus = view.findViewById(R.id.tvStatus)
        rv.layoutManager = LinearLayoutManager(requireContext())

        val stored = Session.stored(requireContext())
        tvAccount.text = when {
            stored != null -> "Signed in as " + stored.email
            Session.isGuest(requireContext()) -> "Guest session - these stay on this phone"
            else -> "Not signed in"
        }

        load()
    }

    private fun load() {
        viewLifecycleOwner.lifecycleScope.launch {
            tvStatus.text = ""
            try {
                val list = AccountManager(requireContext()).messages()
                if (!isAdded || view == null) return@launch
                empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                rv.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
                rv.adapter = MessageAdapter(list, ::speakAgain, ::delete)
            } catch (e: AppErrorException) {
                if (!isAdded || view == null) return@launch
                rv.visibility = View.GONE
                empty.visibility = View.VISIBLE
                tvStatus.text = e.error.text
                if (e.error == AppError.SESSION_EXPIRED) {
                    Session.signOut(requireContext())
                    tvAccount.text = "Not signed in"
                }
            }
        }
    }

    private fun speakAgain(text: String) {
        speaker.speak(text)
    }

    private fun delete(id: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                AccountManager(requireContext()).deleteMessage(id)
            } catch (e: AppErrorException) {
                if (isAdded) tvStatus.text = e.error.text
            }
            if (isAdded) load()
        }
    }

    override fun onDestroyView() {
        speaker.shutdown()
        super.onDestroyView()
    }

    private class MessageAdapter(
        val items: List<MessagesRepository.Message>,
        val onSpeak: (String) -> Unit,
        val onDelete: (String) -> Unit
    ) : RecyclerView.Adapter<MessageAdapter.Holder>() {

        private val stamp = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())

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
            holder.time.text = stamp.format(Date(item.createdAtMillis))
            holder.speak.setOnClickListener { onSpeak(item.text) }
            holder.delete.setOnClickListener { onDelete(item.id) }
        }
    }
}
