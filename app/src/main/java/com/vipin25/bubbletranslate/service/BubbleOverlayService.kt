package com.vipin25.bubbletranslate.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.vipin25.bubbletranslate.DependencyProvider
import com.vipin25.bubbletranslate.domain.model.TranslationUiState
import com.vipin25.bubbletranslate.ui.bubble.BubbleComposable
import kotlinx.coroutines.launch
import kotlin.math.abs
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.core.app.NotificationCompat

class BubbleOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var composeView: ComposeView
    private val overlayLifecycleOwner = OverlayLifecycleOwner()
    
    private var params: WindowManager.LayoutParams? = null
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        
        val channelId = "bubble_service_channel"
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Bubble Translate Service", NotificationManager.IMPORTANCE_LOW)
            notificationManager.createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("BubbleTranslate Active")
            .setContentText("Listening for text selection")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
            
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        
        val currentUiState = mutableStateOf<TranslationUiState>(TranslationUiState.Idle)

        overlayLifecycleOwner.init()

        overlayLifecycleOwner.lifecycleScope.launch {
            DependencyProvider.viewModel(applicationContext).uiState.collect { state ->
                currentUiState.value = state
            }
        }
        
        composeView = ComposeView(this).apply {
            setContent {
                BubbleComposable(
                    uiState = currentUiState.value,
                    onDismiss = { DependencyProvider.viewModel(applicationContext).dismiss() },
                    onLanguageChange = { newLang ->
                        DependencyProvider.viewModel(applicationContext).setLanguage(newLang)
                    }
                )
            }
        }

        composeView.setViewTreeLifecycleOwner(overlayLifecycleOwner)
        composeView.setViewTreeSavedStateRegistryOwner(overlayLifecycleOwner)
        composeView.setViewTreeViewModelStoreOwner(overlayLifecycleOwner)

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 100
        }

        composeView.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params!!.x
                    initialY = params!!.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initialTouchX
                    val dy = event.rawY - initialTouchY
                    params!!.x = initialX + dx.toInt()
                    params!!.y = initialY + dy.toInt()
                    windowManager.updateViewLayout(composeView, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val dx = event.rawX - initialTouchX
                    val dy = event.rawY - initialTouchY
                    if (abs(dx) < 10 && abs(dy) < 10) {
                        view.performClick()
                    }
                    true
                }
                else -> false
            }
        }

        windowManager.addView(composeView, params)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::composeView.isInitialized) {
            windowManager.removeView(composeView)
        }
        overlayLifecycleOwner.destroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val text = intent?.getStringExtra(EXTRA_TEXT) ?: ""

        if (text.isNotBlank()) {
            when (action) {
                ACTION_TRANSLATE -> {
                    DependencyProvider.viewModel(applicationContext).translate(text)
                }
                ACTION_CHECK_LINK -> {
                    DependencyProvider.viewModel(applicationContext).checkLink(text)
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_TRANSLATE = "com.vipin25.bubbletranslate.ACTION_TRANSLATE"
        const val ACTION_CHECK_LINK = "com.vipin25.bubbletranslate.ACTION_CHECK_LINK"
        const val EXTRA_TEXT = "extra_text"
    }
}
