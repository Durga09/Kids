package app.durga.kids

import android.annotation.SuppressLint
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.durga.kids.scene.Stage
import app.durga.kids.ui.AppController
import app.durga.kids.ui.AppUi
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay

class MainActivity : ComponentActivity() {
    private lateinit var stage: Stage
    private lateinit var controller: AppController
    private var glView: GLSurfaceView? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        stage = Stage()
        controller = AppController(this, stage)

        setContent {
            Box(Modifier.fillMaxSize()) {
                AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
                    GLSurfaceView(ctx).apply {
                        setEGLContextClientVersion(3)
                        setEGLConfigChooser(MsaaConfigChooser())
                        preserveEGLContextOnPause = true
                        setRenderer(stage)
                        renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                        setOnTouchListener { _, e -> if (e.actionMasked == MotionEvent.ACTION_DOWN) stage.tapAt(e.x, e.y); true }
                        glView = this; controller.glView = this
                    }
                })
                AppUi(controller)
            }
        }
    }

    override fun onPause() { super.onPause(); controller.onPause(); glView?.onPause() }
    override fun onResume() { super.onResume(); glView?.onResume() }
    override fun onDestroy() { controller.voice.shutdown(); controller.player.release(); super.onDestroy() }
}

/** Prefers 4x MSAA for smooth edges, falls back to a plain RGB888 + depth config. */
private class MsaaConfigChooser : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        val renderable = 0x40 // EGL_OPENGL_ES3_BIT_KHR
        fun attempt(samples: Int): EGLConfig? {
            val attrs = intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, 16,
                EGL10.EGL_RENDERABLE_TYPE, renderable,
                EGL10.EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0, EGL10.EGL_SAMPLES, samples, EGL10.EGL_NONE,
            )
            val out = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
            return if (egl.eglChooseConfig(display, attrs, out, 1, n) && n[0] > 0) out[0] else null
        }
        return attempt(4) ?: attempt(0) ?: throw IllegalStateException("No suitable EGL config")
    }
}
