package com.techfox.bananaprompt.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.tasks.await

object FaceDetectionHelper {

    suspend fun detectFace(context: Context, bitmap: Bitmap): Rect? {
        val highAccuracyOpts = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .build()

        val detector = FaceDetection.getClient(highAccuracyOpts)

        val image = InputImage.fromBitmap(bitmap, 0)

        val faces: List<Face> = detector.process(image).await()

        if (faces.isNotEmpty()) {
            // Find the largest face
            var largestFace: Face? = null
            for (face in faces) {
                if (largestFace == null || face.boundingBox.width() * face.boundingBox.height() > largestFace.boundingBox.width() * largestFace.boundingBox.height()) {
                    largestFace = face
                }
            }
            return largestFace?.boundingBox
        }

        return null
    }
}
