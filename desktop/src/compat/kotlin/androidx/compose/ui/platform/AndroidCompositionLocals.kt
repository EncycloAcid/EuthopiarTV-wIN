package androidx.compose.ui.platform

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.compositionLocalOf
import com.euthopiar.desktop.compat.DesktopPlatform

/** Android-only composition locals, provided by the desktop window (see Main.kt). */
val LocalContext: ProvidableCompositionLocal<Context> = staticCompositionLocalOf { DesktopPlatform.mainActivity }
val LocalConfiguration: ProvidableCompositionLocal<Configuration> = compositionLocalOf { Configuration.current }
val LocalView: ProvidableCompositionLocal<android.view.View> = staticCompositionLocalOf { DesktopPlatform.rootView }
val LocalLifecycleOwner get() = androidx.lifecycle.compose.LocalLifecycleOwner
