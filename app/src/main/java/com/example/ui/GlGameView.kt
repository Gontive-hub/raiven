package com.example.ui

import android.opengl.GLSurfaceView
import android.os.Build
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.engine3d.GameRenderer
import com.example.engine3d.GameWorldSimulation
import com.example.game.HudSnapshot
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay

@Composable
fun GlGameView(
    simulation: GameWorldSimulation,
    onHudSnapshot: (HudSnapshot) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val glSurfaceView = remember(context) {
        var lastX = 0f
        var lastY = 0f
        object : GLSurfaceView(context) {
            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (simulation.isPreviewMode) return super.onTouchEvent(event)
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        lastX = event.x
                        lastY = event.y
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.x - lastX
                        val dy = event.y - lastY
                        lastX = event.x
                        lastY = event.y
                        synchronized(simulation.lock) {
                            simulation.cameraYaw -= dx * 0.0075f
                            simulation.cameraPitch = (simulation.cameraPitch + dy * 0.0045f).coerceIn(0.18f, 0.90f)
                        }
                        return true
                    }
                }
                return super.onTouchEvent(event)
            }
        }.apply {
            setEGLContextClientVersion(2)
            // High-precision RGBA8888 + 24-bit depth buffer + MSAA 4x if supported, graceful fallback
            setEGLConfigChooser(MsaaConfigChooser())
            preserveEGLContextOnPause = true
            setRenderer(GameRenderer(context.applicationContext, simulation, onHudSnapshot))
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceView.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    AndroidView(
        factory = { glSurfaceView },
        modifier = modifier
    )
}

private class MsaaConfigChooser : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        val isEmulator = Build.HARDWARE.contains("ranchu", ignoreCase = true) ||
            Build.HARDWARE.contains("goldfish", ignoreCase = true) ||
            Build.FINGERPRINT.contains("generic", ignoreCase = true) ||
            Build.MODEL.contains("Emulator", ignoreCase = true) ||
            Build.MODEL.contains("sdk_gphone", ignoreCase = true)

        val msaaSpecs = if (isEmulator) {
            emptyList()
        } else {
            listOf(
                // 1. Best on real hardware: 4x MSAA + RGBA8888 + 24-bit depth
                intArrayOf(
                    EGL10.EGL_RENDERABLE_TYPE, 4,
                    EGL10.EGL_RED_SIZE, 8,
                    EGL10.EGL_GREEN_SIZE, 8,
                    EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_ALPHA_SIZE, 8,
                    EGL10.EGL_DEPTH_SIZE, 24,
                    EGL10.EGL_SAMPLE_BUFFERS, 1,
                    EGL10.EGL_SAMPLES, 4,
                    EGL10.EGL_NONE
                ),
                // 2. Fallback: 2x MSAA + RGBA8888 + 16-bit depth
                intArrayOf(
                    EGL10.EGL_RENDERABLE_TYPE, 4,
                    EGL10.EGL_RED_SIZE, 8,
                    EGL10.EGL_GREEN_SIZE, 8,
                    EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_DEPTH_SIZE, 16,
                    EGL10.EGL_SAMPLE_BUFFERS, 1,
                    EGL10.EGL_SAMPLES, 2,
                    EGL10.EGL_NONE
                )
            )
        }

        val attempts = msaaSpecs + listOf(
            // 3. Safe universal (and fast on emulators): RGBA8888 + 24-bit depth
            intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_RED_SIZE, 8,
                EGL10.EGL_GREEN_SIZE, 8,
                EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 24,
                EGL10.EGL_NONE
            ),
            // 4. Minimal safe fallback
            intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_RED_SIZE, 5,
                EGL10.EGL_GREEN_SIZE, 6,
                EGL10.EGL_BLUE_SIZE, 5,
                EGL10.EGL_DEPTH_SIZE, 16,
                EGL10.EGL_NONE
            )
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfig = IntArray(1)
        for (spec in attempts) {
            if (egl.eglChooseConfig(display, spec, configs, 1, numConfig) && numConfig[0] > 0) {
                configs[0]?.let { return it }
            }
        }
        throw IllegalStateException("No compatible OpenGL ES 2.0 EGLConfig found")
    }
}
