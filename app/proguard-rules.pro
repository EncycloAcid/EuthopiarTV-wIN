# Proguard / R8 rules for :app & :core modules (Euthopiar TV)
-keepattributes JavascriptInterface, *Annotation*, InnerClasses, Signature, EnclosingMethod, SourceFile, LineNumberTable, RuntimeVisibleAnnotations, AnnotationDefault

# Preserve JavascriptInterface bridges used by HeadlessWebResolver and YouTube player
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Native P2P / QuickJS engines & coroutines
-keep class com.nuvio.engine.** { *; }
-keep class com.dokar.quickjs.** { *; }
-keep class com.whl.quickjs.** { *; }
-keep class com.quickjs.** { *; }
-keep class app.cash.quickjs.** { *; }
-keep class kotlin.coroutines.jvm.internal.SpillingKt { *; }

# Kotlinx Serialization (@Serializable models across :app & :core)
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.euthopiar.** { *; }
-keep class com.euthopiar.**$Companion { *; }
-keep class com.euthopiar.**$$serializer { *; }

# Keep Room Entities & DAOs
-keep @androidx.room.Entity class com.euthopiar.** { *; }
-keep @androidx.room.Dao interface com.euthopiar.** { *; }

# Euthopiar TV Phone Companion (NanoHTTPD / NanoWSD server, NSD & protocol models)
-keep class fi.iki.elonen.** { *; }
-keep class com.euthopiar.tv.ecosystem.** { *; }

# Preserve YouTube player JS bridge & ZXing QR generator
-keep class com.pierfrancescosoffritti.androidyoutubeplayer.** { *; }
-keep class com.google.zxing.** { *; }

# Suppress benign OkHttp / Conscrypt / BouncyCastle / JSR-305 warnings
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
