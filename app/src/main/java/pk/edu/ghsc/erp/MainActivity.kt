package pk.edu.ghsc.erp

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.edu.ghsc.erp.ui.auth.LoginScreen
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.shared.AppShell
import pk.edu.ghsc.erp.ui.theme.GhscTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { GhscApp() }
    }
}

@Composable
fun GhscApp(vm: AppViewModel = viewModel()) {
    val pref by vm.dark.collectAsStateWithLifecycle()
    val dark = pref ?: isSystemInDarkTheme()
    val session by vm.session.collectAsStateWithLifecycle()

    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val c = WindowCompat.getInsetsController(window, view)
            c.isAppearanceLightStatusBars = false   // top chrome is always a dark/indigo surface
            c.isAppearanceLightNavigationBars = !dark
        }
    }

    GhscTheme(dark) {
        CompositionLocalProvider(LocalToast provides { m: String -> vm.toast(m) }) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val s = session
                if (s == null) LoginScreen(vm) else AppShell(vm, s)
            }
        }
    }
}
