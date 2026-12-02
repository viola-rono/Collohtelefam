# Telefam R8 / ProGuard Rules (Full Mode Compatible)

# Preserve JNI class and native methods for C++ core
-keep class com.telefam.tele.app.core.TelefamNativeCore {
    native <methods>;
    *;
}

# Preserve Moshi generated adapters and DTO models
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class com.telefam.tele.app.data.**Dto { *; }
-keep class com.telefam.tele.app.data.**DtoJsonAdapter { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
    @com.squareup.moshi.Json <methods>;
}

# Preserve WorkManager CoroutineWorker & Room database entities
-keep class com.telefam.tele.app.data.TelefamProfileSyncWorker { *; }
-keep class * extends androidx.room.RoomDatabase
-keep class com.telefam.tele.app.data.local.* { *; }

# Preserve Retrofit / OkHttp interfaces & annotations
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# Preserve Jetpack Credential Manager & Google Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.errorprone.annotations.**

# Preserve Kotlinx Coroutines & Serialization metadata
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }

# Strip verbose debug logs in R8 release builds for security
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
