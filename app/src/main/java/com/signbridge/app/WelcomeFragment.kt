package com.signbridge.app

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment

class WelcomeFragment : Fragment(R.layout.fragment_welcome) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        (requireActivity() as MainActivity).setNavVisible(false)
        view.findViewById<View>(R.id.btnStart).setOnClickListener {
            (requireActivity() as MainActivity).open(HowFragment())
        }
    }
}
