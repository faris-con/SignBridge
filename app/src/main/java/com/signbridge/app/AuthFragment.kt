package com.signbridge.app

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment

class AuthFragment : Fragment(R.layout.fragment_auth) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val activity = requireActivity() as MainActivity
        activity.setNavVisible(false)

        view.findViewById<View>(R.id.btnCreate).setOnClickListener {
            activity.open(AuthFormFragment.newInstance(signup = true))
        }
        view.findViewById<View>(R.id.btnLogin).setOnClickListener {
            activity.open(AuthFormFragment.newInstance(signup = false))
        }
        view.findViewById<View>(R.id.btnGuest).setOnClickListener {
            activity.openRoot(HomeFragment(), "home")
        }
    }
}
