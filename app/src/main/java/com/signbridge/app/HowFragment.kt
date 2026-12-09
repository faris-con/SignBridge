package com.signbridge.app

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment

class HowFragment : Fragment(R.layout.fragment_how) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        (requireActivity() as MainActivity).setNavVisible(false)
        view.findViewById<View>(R.id.btnContinue).setOnClickListener {
            (requireActivity() as MainActivity).open(AuthFragment())
        }
    }
}
