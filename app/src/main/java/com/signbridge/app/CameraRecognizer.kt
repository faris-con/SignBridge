package com.signbridge.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.util.concurrent.Executors

/**
 * Camera + MediaPipe HandLandmarker + the RandomForest model.
 *
 * Pipeline for every frame:
 *   1. CameraX gives us a frame (RGBA), we rotate it upright.
 *   2. MediaPipe finds 21 hand landmarks (x, y in 0..1).
 *   3. HandFeatures turns them into 42 numbers.
 *   4. ForestModel predicts the letter.
 */
class CameraRecognizer(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
    private val onResult: (ForestModel.Prediction?, List<Pair<Float, Float>>?) -> Unit
) {

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var landmarker: HandLandmarker? = null
    private var inFlight = false
    private var lastFrameMs = 0L
    private val model: ForestModel by lazy { ForestModel.fromAssets(context) }

    fun start() {
        val base = BaseOptions.builder()
            .setModelAssetPath("hand_landmarker.task")
            .build()

        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(base)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(1)
            .setMinHandDetectionConfidence(0.3f)
            .setMinHandPresenceConfidence(0.3f)
            .setResultListener { result, _ ->
                inFlight = false
                val hands = result.landmarks()
                if (hands.isEmpty()) {
                    main.post { onResult(null, null) }
                    return@setResultListener
                }
                val lm = hands[0]
                val pts = ArrayList<Pair<Float, Float>>(21)
                for (p in lm) pts.add(p.x() to p.y())
                val prediction = try {
                    model.predict(HandFeatures.normalize(pts))
                } catch (e: Exception) {
                    Log.e(TAG, "predict failed", e)
                    null
                }
                main.post { onResult(prediction, pts) }
            }
            .setErrorListener { e ->
                inFlight = false
                Log.e(TAG, "landmarker error", e)
            }
            .build()

        landmarker = HandLandmarker.createFromOptions(context, options)
        bindCamera()
    }

    private fun bindCamera() {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                val preview = Preview.Builder().build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                analysis.setAnalyzer(executor) { proxy -> analyze(proxy) }

                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    preview,
                    analysis
                )
            } catch (e: Exception) {
                Log.e(TAG, "camera bind failed", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun analyze(proxy: ImageProxy) {
        val now = SystemClock.uptimeMillis()
        if (inFlight || now - lastFrameMs < 60L) {
            proxy.close()
            return
        }
        lastFrameMs = now

        val bitmap: Bitmap? = try {
            proxy.toBitmap()
        } catch (e: Exception) {
            Log.e(TAG, "toBitmap failed", e)
            null
        }
        val rotation = proxy.imageInfo.rotationDegrees
        proxy.close()
        if (bitmap == null) return

        val upright = if (rotation != 0) {
            Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height,
                Matrix().apply { postRotate(rotation.toFloat()) }, true
            )
        } else {
            bitmap
        }

        val image = BitmapImageBuilder(upright).build()
        inFlight = true
        try {
            landmarker?.detectAsync(image, SystemClock.uptimeMillis())
        } catch (e: Exception) {
            inFlight = false
            Log.e(TAG, "detectAsync failed", e)
        }
    }

    fun stop() {
        try { landmarker?.close() } catch (e: Exception) { Log.e(TAG, "close failed", e) }
        landmarker = null
        executor.shutdown()
    }

    companion object {
        private const val TAG = "SignBridge"
    }
}
