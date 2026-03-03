package com.example.sweatworkout.ui.selection

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sweatworkout.data.LibraryScanResult
import com.example.sweatworkout.data.VideoScanner
import com.example.sweatworkout.domain.TransitionType
import com.example.sweatworkout.util.PreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SelectionViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = PreferencesManager(app)
    private val scanner = VideoScanner()

    private val _selectedType = MutableStateFlow(TransitionType.BOXING)
    val selectedType: StateFlow<TransitionType> = _selectedType.asStateFlow()

    private val _scanResult = MutableStateFlow<LibraryScanResult?>(null)
    val scanResult: StateFlow<LibraryScanResult?> = _scanResult.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    init {
        viewModelScope.launch {
            val last = prefs.lastTransitionType.first()
            val parsed = last?.let { runCatching { TransitionType.valueOf(it) }.getOrNull() }
            if (parsed != null) {
                _selectedType.value = parsed
            }
            scan()
        }
    }

    fun setSelectedType(type: TransitionType) {
        _selectedType.value = type
        viewModelScope.launch {
            prefs.setLastTransitionType(type.name)
        }
    }

    fun scan() {
        viewModelScope.launch {
            _isScanning.value = true
            val result = withContext(Dispatchers.IO) {
                scanner.scan(getApplication())
            }
            _scanResult.value = result
            _isScanning.value = false
            Log.d("SelectionVM", "scan: missing=${result.missingFiles.size}, issues=${result.issues.size}")
        }
    }
}

