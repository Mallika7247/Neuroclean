package com.example.neuroclean.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.neuroclean.ai.bodypart.BodyPartDetector
import com.example.neuroclean.ai.manager.AIManager
import com.example.neuroclean.ai.manager.AnalysisResult
import com.example.neuroclean.ai.manager.MedicalAnalysisExecutionResult
import com.example.neuroclean.ai.scantype.ScanTypeDetector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AnalysisUiState {
    object Idle : AnalysisUiState()
    data class Progress(val statusText: String, val progressFloat: Float) : AnalysisUiState()
    data class Success(val result: AnalysisResult) : AnalysisUiState()
    data class Unsupported(val message: String) : AnalysisUiState()
    data class Error(val errorMessage: String) : AnalysisUiState()
}

class AnalysisViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Idle)
    val uiState: StateFlow<AnalysisUiState> = _uiState.asStateFlow()

    fun runAnalysisPipeline(context: Context, bitmap: Bitmap, imageUri: Uri) {
        viewModelScope.launch {
            try {
                // Step 1: Detect Scan Type
                _uiState.value = AnalysisUiState.Progress("Detecting Scan Type...", 0.15f)
                kotlinx.coroutines.delay(400)
                val scanType = ScanTypeDetector.detect(bitmap)

                val (bodyPart, bodyPartConf) = BodyPartDetector.detectWithClassifier(context, bitmap)
                _uiState.value = AnalysisUiState.Progress("TFLite Body Part Detected: ${bodyPart.displayName} (${String.format(java.util.Locale.US, "%.1f", bodyPartConf)}%)", 0.40f)

                // Step 3: AIManager.findModel() & Run Model
                _uiState.value = AnalysisUiState.Progress("Routing to AI Model for ${bodyPart.displayName}...", 0.70f)
                kotlinx.coroutines.delay(500)

                val executionResult = AIManager.analyze(scanType, bodyPart, imageUri)

                when (executionResult) {
                    is MedicalAnalysisExecutionResult.Success -> {
                        _uiState.value = AnalysisUiState.Progress("Generating Diagnostic Report...", 1.0f)
                        kotlinx.coroutines.delay(400)
                        _uiState.value = AnalysisUiState.Success(executionResult.result)
                    }
                    is MedicalAnalysisExecutionResult.Unsupported -> {
                        _uiState.value = AnalysisUiState.Unsupported("This scan type is currently unsupported.")
                    }
                }
            } catch (e: Exception) {
                _uiState.value = AnalysisUiState.Error("Analysis Failed: ${e.message}")
            }
        }
    }
}
