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
import kotlin.random.Random

/**
 * Five questions: the app asks for a letter and watches the camera until you sign it.
 * The quiz uses the real recognizer, not pictures.
 */
class QuizFragment : Fragment(R.layout.fragment_quiz) {

    private val total = 5
    private var index = 0
    private var score = 0
    private var target = "A"
    private var streak = 0
    private var answered = false

    private var recognizer: CameraRecognizer? = null
    private lateinit var tvPrediction: TextView
    private lateinit var tvHint: TextView
    private lateinit var overlay: LandmarkView
    private lateinit var tvQuestion: TextView
    private lateinit var tvFeedback: TextView
    private lateinit var tvProgressLabel: TextView
    private lateinit var tvScore: TextView
    private lateinit var progress: ProgressBar
    private lateinit var btnNext: View

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera() else toast("Camera permission is needed for the quiz")
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val activity = requireActivity() as MainActivity
        activity.setNavVisible(true)
        activity.selectTab("home")

        tvPrediction = view.findViewById(R.id.tvPrediction)
        tvHint = view.findViewById(R.id.tvHint)
        overlay = view.findViewById(R.id.overlay)
        tvQuestion = view.findViewById(R.id.tvQuestion)
        tvFeedback = view.findViewById(R.id.tvFeedback)
        tvProgressLabel = view.findViewById(R.id.tvProgressLabel)
        tvScore = view.findViewById(R.id.tvScore)
        progress = view.findViewById(R.id.quizProgress)
        btnNext = view.findViewById(R.id.btnNext)

        view.findViewById<View>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }
        btnNext.setOnClickListener { next() }

        newQuestion()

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
        recognizer = CameraRecognizer(requireContext(), viewLifecycleOwner, preview) { prediction, points ->
            overlay.setPoints(points)
            tvHint.visibility = if (points == null) View.VISIBLE else View.GONE
            if (prediction != null) {
                tvPrediction.text = prediction.label
                tvPrediction.visibility = View.VISIBLE
            }
            if (!answered && prediction != null) {
                if (prediction.label.equals(target, ignoreCase = true)) {
                    streak++
                    if (streak >= 10) correct()
                } else {
                    streak = 0
                }
            }
        }.also { it.start() }
    }

    private fun newQuestion() {
        answered = false
        streak = 0
        var next = AslData.letters[Random.nextInt(AslData.letters.size)]
        if (next == target && AslData.letters.size > 1) {
            next = AslData.letters[(AslData.letters.indexOf(next) + 1) % AslData.letters.size]
        }
        target = next
        tvQuestion.text = "Show the sign for " + target
        tvProgressLabel.text = "Question " + (index + 1) + " of " + total
        tvScore.text = "Score " + score
        progress.max = total
        progress.progress = index + 1
        tvFeedback.text = ""
        btnNext.visibility = View.GONE
        tvPrediction.text = ""
        tvPrediction.visibility = View.GONE
    }

    private fun correct() {
        answered = true
        score++
        tvScore.text = "Score " + score
        tvFeedback.text = "Correct! That is " + target + "."
        btnNext.visibility = View.VISIBLE
        (btnNext as TextView).text = if (index == total - 1) "See Results" else "Next Question"
    }

    private fun next() {
        if (index == total - 1) {
            (requireActivity() as MainActivity).openRoot(ResultFragment.newInstance(score, total), null)
            (requireActivity() as MainActivity).setNavVisible(false)
            return
        }
        index++
        newQuestion()
    }

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        recognizer?.stop()
        recognizer = null
        super.onDestroyView()
    }
}
