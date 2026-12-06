package com.euthopiar.ui.navigation

/**
 * Which main navigation chrome the app uses. Android TV keeps the side rail; the desktop build
 * replaces this file (desktop/src/main/kotlin, same path) to switch to the [TopNavBar].
 */
object NavChrome {
    const val useTopBar: Boolean = false
}
