package com.example.vision

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.core.content.ContextCompat
import com.example.data.model.FacialExpressionCue
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions

class FacialMoodAnalyzer(
    context: Context,
    private val onCueDetected: (FacialExpressionCue) -> Unit
) {
    private val appContext = context.applicationContext

    private val detector: FaceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .build()
    )

    val cameraController: LifecycleCameraController = LifecycleCameraController(appContext).apply {
        cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
        setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        setImageAnalysisAnalyzer(
            ContextCompat.getMainExecutor(appContext),
            MlKitAnalyzer(
                listOf(detector),
                CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED,
                ContextCompat.getMainExecutor(appContext)
            ) { result ->
                val faces = result.getValue(detector)
                onCueDetected(classifyApproximateCue(faces))
            }
        )
    }

    private fun classifyApproximateCue(faces: List<Face>?): FacialExpressionCue {
        val face = faces?.firstOrNull() ?: return FacialExpressionCue.NO_FACE
        val smile = face.smilingProbability ?: -1f
        val leftEye = face.leftEyeOpenProbability ?: -1f
        val rightEye = face.rightEyeOpenProbability ?: -1f
        val avgEye = if (leftEye >= 0f && rightEye >= 0f) (leftEye + rightEye) / 2f else 0.7f
        val headPitch = face.headEulerAngleX
        val headRoll = kotlin.math.abs(face.headEulerAngleZ)

        return when {
            smile >= 0.58f -> FacialExpressionCue.SMILE
            avgEye in 0f..0.28f && smile in 0f..0.2f -> FacialExpressionCue.TIRED
            avgEye >= 0.88f && smile in 0.1f..0.38f && headPitch > 4f -> FacialExpressionCue.SURPRISE
            smile in 0f..0.06f && avgEye in 0f..0.42f && headPitch < -3f -> FacialExpressionCue.POSSIBLE_CRYING
            smile in 0f..0.12f && headRoll > 8f -> FacialExpressionCue.POSSIBLE_SADNESS
            smile in 0f..0.18f && avgEye > 0.45f -> FacialExpressionCue.POSSIBLE_TENSION
            else -> FacialExpressionCue.NEUTRAL
        }
    }

    fun release() {
        cameraController.clearImageAnalysisAnalyzer()
        detector.close()
    }
}
