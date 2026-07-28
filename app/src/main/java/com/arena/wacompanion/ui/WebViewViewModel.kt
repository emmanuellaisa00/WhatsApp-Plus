package com.arena.wacompanion.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arena.wacompanion.data.DownloadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WebViewViewModel @Inject constructor(private val downloads: DownloadRepository) : ViewModel() {
    fun enqueueDownload(url: String, userAgent: String?, disposition: String?, mimeType: String?, cookies: String?) {
        viewModelScope.launch { downloads.enqueue(url, userAgent, disposition, mimeType, cookies) }
    }
}
