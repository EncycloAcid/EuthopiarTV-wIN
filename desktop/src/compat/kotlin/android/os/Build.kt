package android.os

object Build {
    @JvmField val MODEL: String = System.getProperty("os.name") + " PC"
    @JvmField val MANUFACTURER: String = "Microsoft"
    @JvmField val BRAND: String = "Windows"
    @JvmField val DEVICE: String = "desktop"
    @JvmField val PRODUCT: String = "euthopiar-desktop"
    @JvmField val HARDWARE: String = System.getProperty("os.arch")
    @JvmField val FINGERPRINT: String = "desktop/" + System.getProperty("os.version")
    @JvmField val SUPPORTED_ABIS: Array<String> = arrayOf(System.getProperty("os.arch"))

    object VERSION {
        /** The desktop runtime supports every API the shared code gates on. */
        @JvmField val SDK_INT: Int = 35
        @JvmField val RELEASE: String = System.getProperty("os.version")
    }

    object VERSION_CODES {
        const val BASE = 1; const val KITKAT = 19; const val LOLLIPOP = 21; const val LOLLIPOP_MR1 = 22; const val M = 23
        const val N = 24; const val N_MR1 = 25; const val O = 26; const val O_MR1 = 27; const val P = 28; const val Q = 29
        const val R = 30; const val S = 31; const val S_V2 = 32; const val TIRAMISU = 33; const val UPSIDE_DOWN_CAKE = 34
        const val VANILLA_ICE_CREAM = 35; const val BAKLAVA = 36
    }
}
