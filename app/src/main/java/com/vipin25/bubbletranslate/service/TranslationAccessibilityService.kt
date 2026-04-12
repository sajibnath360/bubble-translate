package com.vipin25.bubbletranslate.service

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.vipin25.bubbletranslate.DependencyProvider

class TranslationAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED) {
            val from = event.fromIndex
            val to = event.toIndex
            val fullText = event.text.firstOrNull()?.toString() ?: ""
            
            if (fullText.isNotEmpty() && from >= 0 && to > from && to <= fullText.length) {
                val selectedText = fullText.substring(from, to)
                if (selectedText.isNotBlank()) {
                    Log.d("TranslationService", "Selected string: $selectedText")
                    DependencyProvider.viewModel(applicationContext).onTextSelected(selectedText)
                }
            }
        }
    }

    override fun onInterrupt() {}
}
