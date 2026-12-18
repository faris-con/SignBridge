package com.signbridge.app

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.signbridge.app.data.AppError
import com.signbridge.app.data.AuthRules
import com.signbridge.app.data.AccountManager
import kotlinx.coroutines.launch

/** Create-account / log-in form, backed by Supabase Auth. */
class AuthFormFragment : Fragment(R.layout.fragment_auth_form) {

    private var signup = true
    private var working = false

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
        val status = view.findViewById<TextView>(R.id.tvError)
        val submit = view.findViewById<MaterialButton>(R.id.btnSubmit)

        val showSignupFields = signup
        etName.visibility = if (showSignupFields) View.VISIBLE else View.GONE
        etConfirm.visibility = if (showSignupFields) View.VISIBLE else View.GONE
        view.findViewById<View>(R.id.lblName).visibility = if (showSignupFields) View.VISIBLE else View.GONE
        view.findViewById<View>(R.id.lblConfirm).visibility = if (showSignupFields) View.VISIBLE else View.GONE
        // "at least 8 characters" is a rule for new accounts, not for logging in
        view.findViewById<View>(R.id.tvPasswordHint).visibility = if (showSignupFields) View.VISIBLE else View.GONE

        view.findViewById<TextView>(R.id.tvTitle).text = if (signup) "Create Account" else "Log In"
        submit.text = if (signup) "Create Account" else "Log In"
        view.findViewById<MaterialButton>(R.id.btnSwitch).text =
            if (signup) "I already have an account" else "Create an account instead"

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<View>(R.id.btnSwitch).setOnClickListener {
            if (working) return@setOnClickListener
            parentFragmentManager.popBackStack()
            (requireActivity() as MainActivity).open(AuthFormFragment.newInstance(!signup))
        }

        submit.setOnClickListener {
            if (working) return@setOnClickListener

            val name = etName.text.toString().trim()
            val email = etEmail.text.toString()
            val password = etPassword.text.toString()
            val confirm = etConfirm.text.toString()

            // Cheap checks first, so an obvious mistake never waits on the network.
            val local = if (signup) {
                AuthRules.validateSignup(name, email, password, confirm)
            } else {
                AuthRules.validateLogin(email, password)
            }
            if (local != null) {
                showMessage(status, local.text, isError = true)
                return@setOnClickListener
            }

            setWorking(submit, true)
            showMessage(status, "", isError = true)

            viewLifecycleOwner.lifecycleScope.launch {
                val account = AccountManager(requireContext())
                val activity = activity as? MainActivity ?: return@launch
                if (signup) {
                    when (val result = account.signUp(name, email, password, confirm)) {
                        is AccountManager.SignUp.SignedIn -> activity.openRoot(HomeFragment(), "home")
                        is AccountManager.SignUp.ConfirmationSent -> {
                            setWorking(submit, false)
                            showMessage(
                                status,
                                "Account created. Check " + email.trim() +
                                    " for the confirmation link, then log in.",
                                isError = false
                            )
                        }
                        is AccountManager.SignUp.Failed -> {
                            setWorking(submit, false)
                            showMessage(status, result.error.text, isError = true)
                        }
                    }
                } else {
                    val error = account.signIn(email, password)
                    if (error == null) {
                        activity.openRoot(HomeFragment(), "home")
                    } else {
                        setWorking(submit, false)
                        showMessage(status, error.text, isError = true)
                    }
                }
            }
        }
    }

    private fun setWorking(button: MaterialButton, busy: Boolean) {
        working = busy
        button.isEnabled = !busy
        button.text = when {
            !busy && signup -> "Create Account"
            !busy -> "Log In"
            signup -> "Creating account..."
            else -> "Logging in..."
        }
    }

    private fun showMessage(view: TextView, text: String, isError: Boolean) {
        view.text = text
        val color = if (isError) R.color.err else R.color.tx2
        view.setTextColor(ContextCompat.getColor(view.context, color))
    }

    companion object {
        fun newInstance(signup: Boolean): AuthFormFragment {
            val f = AuthFormFragment()
            f.arguments = Bundle().apply { putBoolean("signup", signup) }
            return f
        }
    }
}
