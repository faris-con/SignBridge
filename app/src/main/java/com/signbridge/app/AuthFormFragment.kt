package com.signbridge.app

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.fragment.app.Fragment

/** Create-account / log-in form. Details are kept on the phone only. */
class AuthFormFragment : Fragment(R.layout.fragment_auth_form) {

    private var signup = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        signup = arguments?.getBoolean("signup", true) ?: true
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        (requireActivity() as MainActivity).setNavVisible(false)

        val etName = view.findViewById<EditText>(R.id.etName)
        val etEmail = view.findViewById<EditText>(R.id.etEmail)
        val etPassword = view.findViewById<EditText>(R.id.etPassword)
        val etConfirm = view.findViewById<EditText>(R.id.etConfirm)
        val error = view.findViewById<TextView>(R.id.tvError)

        etName.visibility = if (signup) View.VISIBLE else View.GONE
        etConfirm.visibility = if (signup) View.VISIBLE else View.GONE

        view.findViewById<TextView>(R.id.tvTitle).text = if (signup) "Create Account" else "Log In"
        view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSubmit).text =
            if (signup) "Create Account" else "Log In"
        view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSwitch).text =
            if (signup) "I already have an account" else "Create an account instead"

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<View>(R.id.btnSwitch).setOnClickListener {
            parentFragmentManager.popBackStack()
            (requireActivity() as MainActivity).open(AuthFormFragment.newInstance(!signup))
        }

        view.findViewById<View>(R.id.btnSubmit).setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            var message = ""
            if (signup) {
                val name = etName.text.toString().trim()
                if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                    message = "Fill in all fields."
                } else if (!email.matches(Regex("\\S+@\\S+\\.\\S+"))) {
                    message = "Enter a valid email address."
                } else if (password.length < 6) {
                    message = "Use at least 6 characters for the password."
                } else if (password != etConfirm.text.toString()) {
                    message = "Passwords do not match."
                }
                if (message.isEmpty()) {
                    Prefs.setName(requireContext(), name)
                }
            } else {
                if (email.isEmpty() || password.isEmpty()) {
                    message = "Enter your email and password."
                } else if (!email.matches(Regex("\\S+@\\S+\\.\\S+"))) {
                    message = "Enter a valid email address."
                }
            }
            error.text = message
            if (message.isEmpty()) {
                (requireActivity() as MainActivity).openRoot(HomeFragment(), "home")
            }
        }
    }

    companion object {
        fun newInstance(signup: Boolean): AuthFormFragment {
            val f = AuthFormFragment()
            f.arguments = Bundle().apply { putBoolean("signup", signup) }
            return f
        }
    }
}
