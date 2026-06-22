################################################################################
# ShieldDNS R8 / ProGuard configuration (release, full mode).
#
# Goals:
#   * Keep everything R8 needs to NOT break: Room, Hilt, AIDL, Compose, OkHttp,
#     Retrofit, Lottie, Coil, kotlinx serialization-free JSON (we hand-roll).
#   * Strip Timber logging bodies in release (no-op tree is planted anyway, but
#     this removes the call sites too).
#   * Never keep anything that would leak debug info.
################################################################################

# --- Keep generic signatures, annotations, source for crash readability -------
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault
-keepattributes Exceptions

# --- Kotlin metadata ----------------------------------------------------------
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-keepclassmembers class **$WhenMappings { <fields>; }

# --- Coroutines ---------------------------------------------------------------
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# --- AIDL / Parcelable --------------------------------------------------------
# Generated Stub/Proxy classes and our Parcelable IPC models must survive.
-keep class com.holoraperformance.shielddns.service.aidl.** { *; }
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# --- VPN service / receivers (referenced from manifest) -----------------------
-keep class com.holoraperformance.shielddns.service.ShieldVpnService { *; }
-keep class com.holoraperformance.shielddns.service.BootReceiver { *; }
-keep class com.holoraperformance.shielddns.service.NotificationActionReceiver { *; }
-keep class com.holoraperformance.shielddns.ShieldApplication { *; }
-keep class com.holoraperformance.shielddns.MainActivity { *; }

# --- Hilt / Dagger ------------------------------------------------------------
-keep,allowobfuscation,allowshrinking class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.* { *; }
-keepclasseswithmembernames class * { @dagger.* <fields>; }
-keepclasseswithmembernames class * { @dagger.* <methods>; }
-keep class hilt_aggregated_deps.** { *; }
-keep class **_HiltModules** { *; }
-dontwarn dagger.hilt.**

# --- Room ---------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# --- WorkManager (Hilt worker factory) ----------------------------------------
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class androidx.hilt.work.** { *; }

# --- OkHttp / Retrofit --------------------------------------------------------
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep,allowobfuscation,allowshrinking class retrofit2.Response

# --- Compose ------------------------------------------------------------------
-keep class androidx.compose.runtime.** { *; }
-dontwarn androidx.compose.**

# --- Lottie -------------------------------------------------------------------
-keep class com.airbnb.lottie.** { *; }
-dontwarn com.airbnb.lottie.**

# --- Coil ---------------------------------------------------------------------
-keep class coil.** { *; }
-dontwarn coil.**

# --- Our core engine models serialized to disk (binary Trie/Bloom + JSON) -----
# Field/class names are written into the on-disk format, so don't rename them.
-keep class com.holoraperformance.shielddns.core.matcher.** { *; }
-keep class com.holoraperformance.shielddns.core.buffer.** { *; }
-keep class com.holoraperformance.shielddns.core.reputation.** { *; }

# --- Strip Timber log calls in release ----------------------------------------
-assumenosideeffects class timber.log.Timber {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
}
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
}

# --- Security: do not keep line numbers in release (no source map leak) -------
-renamesourcefileattribute SourceFile
