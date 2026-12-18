package com.signbridge.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.signbridge.app.data.AccountManager
import kotlinx.coroutines.launch

/** Live camera recognition: hand landmarks, the model's letter, and a sentence you can speak. */
class RecognizeFragment : Fragment(R.layout.fragment_recognize) {

    private var recognizer: CameraRecognizer? = null
    private lateinit var speaker: Speaker
    private lateinit var acc: LetterAccumulator

    private lateinit var tvPrediction: TextView
    private lateinit var tvSentence: TextView
    private lateinit var tvHint: TextView
    private lateinit var progress: ProgressBar
    private lateinit var overlay: LandmarkView

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera() else toast("Camera permission is needed to read signs")
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val activity = requireActivity() as MainActivity
        activity.setNavVisible(true)
        activity.selectTab("home")

        acc = LetterAccumulator(Prefs.confirmFrames(requireContext()))
        speaker = Speaker(requireContext())
        speaker.setLanguage(Prefs.ttsLang(requireContext()))

        tvPrediction = view.findViewById(R.id.tvPrediction)
        tvSentence = view.findViewById(R.id.tvSentence)
        tvHint = view.findViewById(R.id.tvHint)
        progress = view.findViewById(R.id.progress)
        overlay = view.findViewById(R.id.overlay)

        view.findViewById<View>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<View>(R.id.btnSpace).setOnClickListener {
            acc.space()
            render()
        }
        view.findViewById<View>(R.id.btnDelete).setOnClickListener {
            acc.delete()
            render()
        }
        view.findViewById<View>(R.id.btnClear).setOnClickListener {
            acc.clear()
            render()
        }
        view.findViewById<View>(R.id.btnSpeak).setOnClickListener { speak() }

        render()

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        val preview = view?.findViewById<PreviewView>(R.id.preview) ?: return
        recognizer = CameraRecognizer(
            requireContext(),
            viewLifecycleOwner,
            preview
        ) { prediction, points ->
            overlay.setPoints(points)
            tvHint.visibility = if (points == null) View.VISIBLE else View.GONE
            acc.onPrediction(prediction?.label)
            if (prediction != null) tvPrediction.text = prediction.label
            render()
        }.also { it.start() }
    }

    private fun render() {
        tvSentence.text = if (acc.sentence.isEmpty()) "-" else acc.sentence
        progress.progress = (acc.progress * 100).toInt()
        if (acc.current.isEmpty()) {
            tvPrediction.text = ""
            tvPrediction.visibility = View.GONE
        } else {
            tvPrediction.text = acc.current
            tvPrediction.visibility = View.VISIBLE
        }
    }

    private fun speak() {
        val text = acc.sentence.trim()
        if (text.isEmpty()) {
            toast("Nothing to speak yet")
            return
        }
        speaker.speak(text)
        // The sentence is saved to the database against the account that is signed in,
        // so Messages shows this account's sentences and nobody else's.
        viewLifecycleOwner.lifecycleScope.launch {
            val problem = AccountManager(requireContext()).saveMessage(text)
            if (isAdded) toast(if (problem == null) "Saved to Messages" else "Not saved: " + problem.text)
        }
    }

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        recognizer?.stop()
        recognizer = null
        speaker.shutdown()
        super.onDestroyView()
    }
}
