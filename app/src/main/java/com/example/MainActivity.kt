package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.audio.PlaybackService
import com.example.audio.WebAudioKeepAliveService
import com.example.ui.SonoraApp
import com.example.ui.theme.SonoraTheme

class MainActivity : ComponentActivity() {

    private var openNowPlayingSignal by mutableIntStateOf(0)
    private var openBrowserSignal by mutableIntStateOf(0)
    private var isInPipMode by mutableStateOf(false)
    private var canAutoEnterPip: Boolean = false
    private var pipAspectWidth: Int = 16
    private var pipAspectHeight: Int = 9

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            SonoraTheme {
                SonoraApp(
                    openNowPlayingSignal = openNowPlayingSignal,
                    openBrowserSignal = openBrowserSignal,
                    isInPipMode = isInPipMode,
                    onEnterNativePip = { width, height ->
                        enterSonoraPipMode(width, height)
                    },
                    onUpdatePipAutoEnter = { enabled, width, height ->
                        updatePipAutoEnter(enabled, width, height)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (canAutoEnterPip && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            enterSonoraPipMode(pipAspectWidth, pipAspectHeight)
        }
    }

    private fun buildPipParams(
        aspectWidth: Int,
        aspectHeight: Int,
        autoEnterEnabled: Boolean
    ): PictureInPictureParams? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val safeW = aspectWidth.coerceIn(1, 32)
        val safeH = aspectHeight.coerceIn(1, 32)
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(safeW, safeH))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(autoEnterEnabled)
            builder.setSeamlessResizeEnabled(true)
        }
        return builder.build()
    }

    private fun updatePipAutoEnter(enabled: Boolean, aspectWidth: Int = 16, aspectHeight: Int = 9) {
        canAutoEnterPip = enabled
        pipAspectWidth = aspectWidth
        pipAspectHeight = aspectHeight
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                buildPipParams(aspectWidth, aspectHeight, autoEnterEnabled = enabled)?.let { params ->
                    setPictureInPictureParams(params)
                }
            }
        }
    }

    private fun enterSonoraPipMode(aspectWidth: Int = 16, aspectHeight: Int = 9) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (isInPictureInPictureMode) return
        runCatching {
            val params = buildPipParams(aspectWidth, aspectHeight, autoEnterEnabled = canAutoEnterPip)
                ?: return
            enterPictureInPictureMode(params)
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val shouldOpenNowPlaying = intent.action == PlaybackService.ACTION_OPEN_NOW_PLAYING ||
            intent.getBooleanExtra(PlaybackService.EXTRA_OPEN_NOW_PLAYING, false)
        if (shouldOpenNowPlaying) {
            openNowPlayingSignal += 1
            intent.removeExtra(PlaybackService.EXTRA_OPEN_NOW_PLAYING)
        }

        val shouldOpenBrowser = intent.action == WebAudioKeepAliveService.ACTION_OPEN_BROWSER ||
            intent.getBooleanExtra(WebAudioKeepAliveService.EXTRA_OPEN_BROWSER, false)
        if (shouldOpenBrowser) {
            openBrowserSignal += 1
            intent.removeExtra(WebAudioKeepAliveService.EXTRA_OPEN_BROWSER)
        }
    }
}
