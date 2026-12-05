package org.iwan.FarmGame

import android.opengl.GLSurfaceView
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import org.iwan.FarmGame.game.GameScreen
import org.iwan.FarmGame.game.GameState
import org.iwan.FarmGame.ui.theme.FarmGameTheme

class GameViewModel : ViewModel() {
    val game = GameState()
}

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()
    private var glView: GLSurfaceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FarmGameTheme {
                GameScreen(vm.game) { glView = it }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        glView?.onResume()
    }

    override fun onPause() {
        super.onPause()
        glView?.onPause()
        val g = vm.game
        g.joyX = 0f
        g.joyY = 0f
        if (!g.showTitle) g.save(this)
    }
}
