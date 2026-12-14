# BrewQuest R8 / ProGuard Rules

# Preserve generic signatures, annotations, and inner classes for Retrofit & Gson
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault

# Keep all data models (Gson serialization + Parcelable)
-keep class com.brewquest.app.data.model.** { *; }
-keepclassmembers class com.brewquest.app.data.model.** { *; }

# Keep Retrofit service interfaces and method signatures
-keep,allowobfuscation,allowshrinking interface com.brewquest.app.data.remote.** { *; }
-keepclassmembers interface com.brewquest.app.data.remote.** { *; }

# Gson rules
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# Parcelable CREATOR preservation
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Retrofit2 & OkHttp3 standard rules
-dontwarn retrofit2.**
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
