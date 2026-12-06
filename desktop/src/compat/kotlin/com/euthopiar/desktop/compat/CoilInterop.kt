package com.euthopiar.desktop.compat

import coil3.PlatformContext

/** On the JVM Coil has a single platform context; Android call sites pass their Context. */
@Suppress("UNUSED_PARAMETER", "NOTHING_TO_INLINE")
inline fun coilCtx(any: Any?): PlatformContext = PlatformContext.INSTANCE
