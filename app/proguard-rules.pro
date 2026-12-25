# LahjaKey ProGuard / R8 Full Mode Keep Rules

# Keep Kotlin attributes and metadata for reflection/serialization
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# kotlinx.serialization
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.abdulrahman.lahjakey.**$$serializer { *; }
-keepclassmembers class com.abdulrahman.lahjakey.** {
    *** Companion;
}
-keepclasseswithmembers class com.abdulrahman.lahjakey.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.abdulrahman.lahjakey.ai.model.** { *; }
-keepclassmembers @kotlinx.serialization.Serializable class com.abdulrahman.lahjakey.ai.model.** { *; }
-keep @kotlinx.serialization.Serializable class com.abdulrahman.lahjakey.data.backup.** { *; }
-keepclassmembers @kotlinx.serialization.Serializable class com.abdulrahman.lahjakey.data.backup.** { *; }
-keep @kotlinx.serialization.Serializable class com.abdulrahman.lahjakey.ime.emoji.** { *; }
-keepclassmembers @kotlinx.serialization.Serializable class com.abdulrahman.lahjakey.ime.emoji.** { *; }
-keep @kotlinx.serialization.Serializable class com.abdulrahman.lahjakey.domain.offline.model.** { *; }
-keepclassmembers @kotlinx.serialization.Serializable class com.abdulrahman.lahjakey.domain.offline.model.** { *; }
-keep @kotlinx.serialization.Serializable class com.abdulrahman.lahjakey.domain.localai.** { *; }
-keepclassmembers @kotlinx.serialization.Serializable class com.abdulrahman.lahjakey.domain.localai.** { *; }
-keepclassmembers class kotlinx.serialization.internal.** { *; }

# Room database & generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.abdulrahman.lahjakey.data.local.**_Impl { *; }
-keep @androidx.room.Entity class com.abdulrahman.lahjakey.data.local.** { *; }
-keepclassmembers @androidx.room.Entity class com.abdulrahman.lahjakey.data.local.** { *; }
-dontwarn androidx.room.paging.**

# OkHttp3 & Okio
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn kotlin.internal.**
-dontwarn okhttp3.internal.platform.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.android.AndroidDispatcherFactory { *; }

# Core Android Entry Points
-keep public class com.abdulrahman.lahjakey.LahjaKeyApplication { *; }
-keep public class com.abdulrahman.lahjakey.MainActivity { *; }
-keep public class com.abdulrahman.lahjakey.ime.LahjaInputMethodService { *; }
-keep public class com.abdulrahman.lahjakey.ime.VoiceInputActivity { *; }

# Strip debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
