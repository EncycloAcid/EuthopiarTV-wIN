package androidx.datastore.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.euthopiar.desktop.compat.DesktopPaths
import okio.Path.Companion.toOkioPath
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

private val stores = ConcurrentHashMap<String, DataStore<Preferences>>()

/** Same API as the Android `preferencesDataStore` delegate; file lives in the app data dir. */
fun preferencesDataStore(name: String): ReadOnlyProperty<Context, DataStore<Preferences>> =
    ReadOnlyProperty { _: Context, _: KProperty<*> ->
        stores.getOrPut(name) {
            PreferenceDataStoreFactory.createWithPath(
                produceFile = { File(DesktopPaths.datastore, "$name.preferences_pb").toOkioPath() }
            )
        }
    }
