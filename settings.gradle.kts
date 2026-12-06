import java.util.Properties

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
rootProject.name = "Euthopiar"

// The Android TV modules need an Android SDK; the Windows desktop module does not.
// On a machine without an SDK (for example a Windows build agent), or when
// -Peuthopiar.desktopOnly=true is passed, only the desktop module is configured.
val localProps = Properties().apply {
    val f = file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val hasAndroidSdk = localProps.getProperty("sdk.dir") != null ||
    System.getenv("ANDROID_HOME") != null ||
    System.getenv("ANDROID_SDK_ROOT") != null
val desktopOnly = providers.gradleProperty("euthopiar.desktopOnly").orNull?.toBoolean() ?: !hasAndroidSdk

if (!desktopOnly) {
    include(":core", ":app")
}
include(":desktop")
