package com.signbridge.app

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.signbridge.app.data.AppError
import com.signbridge.app.data.Session
import com.signbridge.app.data.SupabaseConfig

class AuthFragment : Fragment(R.layout.fragment_auth) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val activity = requireActivity() as MainActivity
        activity.setNavVisible(false)

        val notice = view.findViewById<TextView>(R.id.tvNotice)
        notice.text = if (SupabaseConfig.isConfigured) {
            "Your account and your messages are kept in your Supabase project. Nothing else leaves the phone."
        } else {
            AppError.NOT_CONFIGURED.text
        }

        view.findViewById<View>(R.id.btnCreate).setOnClickListener {
            activity.open(AuthFormFragment.newInstance(signup = true))
        }
        view.findViewById<View>(R.id.btnLogin).setOnClickListener {
            activity.open(AuthFormFragment.newInstance(signup = false))
        }
        view.findViewById<View>(R.id.btnGuest).setOnClickListener {
            Session.continueAsGuest(requireContext())
            activity.openRoot(HomeFragment(), "home")
        }
    }
}
