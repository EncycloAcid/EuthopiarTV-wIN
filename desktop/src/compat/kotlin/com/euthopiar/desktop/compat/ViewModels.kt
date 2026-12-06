package com.euthopiar.desktop.compat

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import kotlin.reflect.KClass

/**
 * Android's default ViewModel factory (SavedStateViewModelFactory) constructs AndroidViewModels
 * with the Application; the JVM default only calls no-arg constructors. This factory restores
 * the Android behaviour. Shared code's `viewModel()` import is pointed here by the build.
 */
object DesktopViewModelFactory : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        val cls = modelClass.java
        val app = DesktopPlatform.application
        cls.constructors.firstOrNull { it.parameterTypes.contentEquals(arrayOf(Application::class.java)) }
            ?.let { return cls.cast(it.newInstance(app)) }
        cls.constructors.firstOrNull { it.parameterTypes.contentEquals(arrayOf(Application::class.java, SavedStateHandle::class.java)) }
            ?.let { return cls.cast(it.newInstance(app, SavedStateHandle())) }
        cls.constructors.firstOrNull { it.parameterTypes.contentEquals(arrayOf(SavedStateHandle::class.java)) }
            ?.let { return cls.cast(it.newInstance(SavedStateHandle())) }
        return cls.getDeclaredConstructor().apply { isAccessible = true }.newInstance()
    }
}

object RootViewModelStoreOwner : ViewModelStoreOwner {
    override val viewModelStore: ViewModelStore = ViewModelStore()
}

@Composable
inline fun <reified VM : ViewModel> viewModel(
    viewModelStoreOwner: ViewModelStoreOwner = LocalViewModelStoreOwner.current ?: RootViewModelStoreOwner,
    key: String? = null,
    factory: ViewModelProvider.Factory? = null,
    extras: CreationExtras = CreationExtras.Empty,
): VM = androidx.lifecycle.viewmodel.compose.viewModel(VM::class, viewModelStoreOwner, key, factory ?: DesktopViewModelFactory, extras)

/** NavController that also receives "back" when no BackHandler consumes it (Android system back). */
@Composable
fun rememberDesktopNavController(): NavHostController {
    val nav = rememberNavController()
    DisposableEffect(nav) {
        val entry = BackDispatcher.Entry { nav.popBackStack() }
        BackDispatcher.setFallback(entry)
        onDispose { BackDispatcher.clearFallback(entry) }
    }
    return nav
}
