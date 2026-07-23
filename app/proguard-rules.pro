# Add project specific ProGuard rules here.

# --- Gson ---------------------------------------------------------------
# Gson resolves fields reflectively, so the API DTOs must keep their names and
# their generic signatures (List<DiscogsTrack> etc. would be erased otherwise).
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault

-keep class dev.lsy.vinylscrobbler.data.remote.discogs.** { *; }
-keep class dev.lsy.vinylscrobbler.data.remote.lastfm.** { *; }

# Kotlin data classes with default values carry a synthetic constructor that
# Gson never calls — keep every constructor of the DTOs above.
-keepclassmembers class dev.lsy.vinylscrobbler.data.remote.** {
    <init>(...);
}

-dontwarn com.google.gson.**
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# --- Retrofit / OkHttp --------------------------------------------------
# Both ship consumer rules; these cover the pieces R8 full mode still trims.
-keepattributes Exceptions
-if interface * { @retrofit2.http.* public *** *(...); }
-keep,allowoptimization,allowshrinking,allowobfuscation class <3>
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
