package androidx.activity.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.euthopiar.desktop.compat.BackDispatcher

/**
 * Same contract as androidx.activity BackHandler: the most recently composed enabled handler
 * receives "back" (Esc, Backspace outside text fields, mouse back button, or the window's back
 * affordance).
 */
@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val current = rememberUpdatedState(onBack)
    val entry = remember { BackDispatcher.Entry { current.value() } }
    SideEffect { entry.enabled = enabled }
    DisposableEffect(entry) {
        BackDispatcher.push(entry)
        onDispose { BackDispatcher.remove(entry) }
    }
}

@Composable
fun <I, O> rememberLauncherForActivityResult(
    contract: androidx.activity.result.contract.ActivityResultContract<I, O>,
    onResult: (O) -> Unit
): androidx.activity.result.ActivityResultLauncher<I> {
    val cb = rememberUpdatedState(onResult)
    return remember(contract) {
        object : androidx.activity.result.ActivityResultLauncher<I>() {
            override fun launch(input: I) { contract.launchDesktop(input) { cb.value(it) } }
        }
    }
}
